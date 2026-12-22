package com.lingotrack.ui.page;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.service.BackupService;
import com.lingotrack.service.ImportReport;
import com.lingotrack.service.ImportReport.SkippedRow;
import com.lingotrack.service.VocabularyTransferService;
import com.lingotrack.ui.FileDialogs;
import com.lingotrack.ui.FormDialog;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import javafx.scene.Node;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Words as a table and all data as one file. */
@Component
class DataCards {

    private static final String TABLE = "csv";
    private static final String DATABASE = "db";
    private static final int SHOWN_ROWS = 8;
    private static final double REPORT_WIDTH = 520;

    private final VocabularyTransferService transfer;
    private final BackupService backups;
    private final FileDialogs files;
    private final FormDialog dialogs;
    private final Texts texts;

    DataCards(VocabularyTransferService transfer, BackupService backups, FileDialogs files, FormDialog dialogs,
              Texts texts) {
        this.transfer = transfer;
        this.backups = backups;
        this.files = files;
        this.dialogs = dialogs;
        this.texts = texts;
    }

    VBox table(LearningTrack track, Navigator navigator) {
        VBox card = PageLayout.section(texts.get("data.table", texts.trackName(track.details())),
                Ui.paragraph(texts.get("data.tableHint"), "soft", "small"));
        card.getChildren().addAll(Ui.spacer(), Ui.row(10,
                Ui.secondary(texts.get("data.export"), Icon.DOWNLOAD_SIMPLE, () -> exportWords(card, track, navigator)),
                Ui.secondary(texts.get("data.import"), Icon.UPLOAD_SIMPLE, () -> importWords(card, track, navigator))));
        return card;
    }

    VBox backup(Navigator navigator) {
        VBox card = PageLayout.section(texts.get("data.backup"),
                Ui.paragraph(texts.get("data.backupHint"), "soft", "small"));
        card.getChildren().addAll(Ui.spacer(), Ui.row(10,
                Ui.secondary(texts.get("data.save"), Icon.DATABASE, () -> saveBackup(card, navigator)),
                Ui.secondary(texts.get("data.restore"), Icon.ARROW_COUNTER_CLOCKWISE,
                        () -> chooseBackup(card, navigator))));
        return card;
    }

    private void exportWords(Node near, LearningTrack track, Navigator navigator) {
        files.chooseNew(near, texts.get("data.export"), "lingotrack-" + track.details().languages().target() + ".csv",
                TABLE).ifPresent(file ->
                navigator.notify(texts.get("data.exported", transfer.exportTo(file, track.id()))));
    }

    private void importWords(Node near, LearningTrack track, Navigator navigator) {
        files.chooseExisting(near, texts.get("data.import"), TABLE).ifPresent(file -> {
            ImportReport report = transfer.importFrom(file, track.id());
            navigator.refresh();
            navigator.showDialog(describe(report, navigator));
        });
    }

    private Node describe(ImportReport report, Navigator navigator) {
        VBox rows = Ui.column(14,
                Ui.label(texts.get("data.report"), "heading"),
                Ui.row(8, Ui.label(texts.get("data.added", report.added()), "badge", "color-mint"),
                        Ui.label(texts.get("data.duplicates", report.duplicates().size()), "badge", "color-amber"),
                        Ui.label(texts.get("data.errors", report.errors().size()), "badge", "color-coral")));
        // rows with mistakes first: something can be done about them
        List<SkippedRow> skipped = Stream.concat(report.errors().stream(), report.duplicates().stream()).toList();
        skipped.stream().limit(SHOWN_ROWS).map(this::describe).forEach(rows.getChildren()::add);
        if (skipped.size() > SHOWN_ROWS) {
            rows.getChildren().add(Ui.paragraph(texts.get("data.more", skipped.size() - SHOWN_ROWS), "soft"));
        }
        rows.getChildren().add(Ui.primary(texts.get("button.close"), null, navigator::closeDialog));
        rows.setPrefWidth(REPORT_WIDTH);
        return rows;
    }

    private Node describe(SkippedRow row) {
        return Ui.column(1, Ui.label(texts.get("data.row", row.number(), row.term()), "strong", "small"),
                Ui.paragraph(texts.of(row.reason()), "soft", "small"));
    }

    private void saveBackup(Node near, Navigator navigator) {
        files.chooseNew(near, texts.get("data.save"), backups.suggestName(), DATABASE).ifPresent(file -> {
            backups.saveTo(file);
            navigator.notify(texts.get("data.saved"));
        });
    }

    private void chooseBackup(Node near, Navigator navigator) {
        files.chooseExisting(near, texts.get("data.restore"), DATABASE).ifPresent(file ->
                dialogs.confirm(navigator, texts.get("data.restoreQuestion", file.getFileName()),
                        texts.get("data.restoreText"), texts.get("data.restore"), Icon.ARROW_COUNTER_CLOCKWISE,
                        () -> restore(file, navigator)));
    }

    private void restore(Path file, Navigator navigator) {
        backups.restoreFrom(file);
        navigator.refresh();
        navigator.notify(texts.get("data.restored"));
    }
}
