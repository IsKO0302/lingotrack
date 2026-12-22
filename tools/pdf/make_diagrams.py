import sys, html
out = sys.argv[1]
F = 'font-family="Segoe UI, Arial, sans-serif"'
def box(x, y, w, h, fill, stroke, title, lines=(), tcol='#222638', r=10, tsize=15):
    s = f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" stroke="{stroke}" stroke-width="1.5"/>'
    s += f'<text x="{x+w/2}" y="{y+24}" text-anchor="middle" font-size="{tsize}" font-weight="700" fill="{tcol}" {F}>{html.escape(title)}</text>'
    for i, l in enumerate(lines):
        s += f'<text x="{x+w/2}" y="{y+46+i*18}" text-anchor="middle" font-size="12" fill="#5F657B" {F}>{html.escape(l)}</text>'
    return s
def arrow(x1, y1, x2, y2, label='', col='#8B91A8'):
    s = f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{col}" stroke-width="2" marker-end="url(#a)"/>'
    if label:
        s += f'<text x="{(x1+x2)/2+8}" y="{(y1+y2)/2+4}" font-size="11.5" fill="#5F657B" {F}>{html.escape(label)}</text>'
    return s
DEFS = '<defs><marker id="a" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="#8B91A8"/></marker></defs>'
def svg(w, h, body):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}">{DEFS}{body}</svg>'

# 1. layers
b = ''
b += box(170, 10, 420, 70, '#E9EDFD', '#5574E8', 'ui · JavaFX penceresi', ['MainWindow, SectionPage (11 sayfa), diyaloglar, oturum ekranları'], '#3F5BD0')
b += box(170, 120, 420, 70, '#F0ECFD', '#927BE8', 'service · kullanım senaryoları', ['StudySessionService, VocabularyService, GrammarService …'], '#6A4FD0')
b += box(20, 240, 330, 86, '#E2F6F0', '#78CFB4', 'domain · learning · review · grammar', ['Kurallar, saf Java', 'Spring, SQL ve JavaFX bilmez'], '#1F7A60')
b += box(410, 240, 330, 86, '#FFF4DC', '#E9B44C', 'repository · veri erişimi', ['Arayüzler + Jdbc… sınıfları', 'SQL yalnızca burada (JdbcClient)'], '#8A5A00')
b += box(410, 370, 330, 70, '#F6F7FB', '#8B91A8', 'SQLite · data/lingotrack.db', ['15 tablo, V1–V8 göçleri'])
b += box(20, 370, 330, 70, '#F6F7FB', '#8B91A8', 'Spring Boot (web yok)', ['Nesneleri bağlar, transaction açar'])
b += arrow(380, 80, 380, 118, 'kullanıcı işlemi')
b += arrow(300, 190, 200, 238, 'kuralları kullanır')
b += arrow(460, 190, 560, 238, 'veri ister')
b += arrow(575, 326, 575, 368, 'SQL')
open(out + '/architecture.svg', 'w', encoding='utf-8').write(svg(760, 450, b))

# 2. one answer
b = ''
steps = [('SessionView', 'JavaFX', '#E9EDFD', '#5574E8'), ('StudySessionService', 'tek transaction', '#F0ECFD', '#927BE8'),
         ('Question.rate()', 'çok biçimli', '#E2F6F0', '#78CFB4'), ('LeitnerReviewStrategy', 'yeni kutu, tarih', '#E2F6F0', '#78CFB4'),
         ('Jdbc… Repository', 'cevap + ilerleme', '#FFF4DC', '#E9B44C')]
for i, (t, s, f, st) in enumerate(steps):
    x = 10 + i * 152
    b += box(x, 20, 140, 70, f, st, t, [s], tsize=12.5)
    if i:
        b += arrow(x - 12, 55, x - 2, 55)
b += f'<text x="380" y="122" text-anchor="middle" font-size="12.5" fill="#5F657B" {F}>Bir adım başarısız olursa transaction geri alınır: cevap, kutu güncellenmeden kaydedilemez.</text>'
open(out + '/answer-flow.svg', 'w', encoding='utf-8').write(svg(770, 135, b))

# 3. ERD
T = {
 'languages': (20, 20, ['code (PK)', 'name_tr, native_name']),
 'app_profile': (280, 20, ['id = 1 (PK)', 'theme, interface_language', 'reduced_motion']),
 'achievements': (540, 20, ['code (PK)', 'metric, threshold']),
 'earned_achievements': (800, 20, ['achievement_code + profile_id', 'earned_at']),
 'learning_tracks': (280, 190, ['id (PK), profile_id', 'source/target_language_code', 'daily_goal, is_active']),
 'categories': (20, 370, ['id (PK), track_id', 'name, color, image_key']),
 'vocabulary_items': (280, 370, ['id (PK), track_id, category_id', 'term, translation, cefr_level', 'image_key, archived_at']),
 'study_sessions': (540, 370, ['id (PK), track_id', 'session_type, completed_at']),
 'grammar_course_state': (800, 190, ['track_id (PK)', 'start_level, next_lesson_id']),
 'review_progress': (280, 560, ['vocabulary_item_id (PK)', 'box 1–5, due_at']),
 'session_answers': (540, 560, ['id (PK), session_id', 'question_type, rating', 'box_before, box_after']),
 'grammar_lesson_progress': (800, 370, ['track_id + lesson_id', 'attempts, best_correct']),
 'grammar_attempts': (800, 560, ['id (PK), track_id, lesson_id', 'correct, total']),
 'grammar_answers': (800, 730, ['attempt_id + exercise_id', 'answer, is_correct']),
 'own_pictures': (20, 560, ['image_key (PK)', 'content (BLOB)', 'anahtarla bağlanır, FK yok']),
}
W, H = 230, 106
col = lambda n: ('#E9EDFD', '#5574E8') if n in ('languages', 'app_profile', 'learning_tracks') else \
    ('#F0ECFD', '#927BE8') if n.startswith('grammar') else ('#FFF4DC', '#E9B44C') if 'achievement' in n else \
    ('#F6F7FB', '#8B91A8') if n == 'own_pictures' else ('#E2F6F0', '#78CFB4')
def anchor(a, b):
    ax, ay, _ = T[a]; bx, by, _ = T[b]
    acx, acy, bcx, bcy = ax + W/2, ay + H/2, bx + W/2, by + H/2
    if abs(acx - bcx) > abs(acy - bcy):
        return (ax + W if bcx > acx else ax, acy, bx if bcx > acx else bx + W, bcy)
    return (acx, ay + H if bcy > acy else ay, bcx, by if bcy > acy else by + H)
R = [('languages', 'app_profile'), ('languages', 'learning_tracks'), ('app_profile', 'learning_tracks'),
     ('learning_tracks', 'categories'), ('learning_tracks', 'vocabulary_items'), ('learning_tracks', 'study_sessions'),
     ('categories', 'vocabulary_items'), ('vocabulary_items', 'review_progress'), ('study_sessions', 'session_answers'),
     ('vocabulary_items', 'session_answers'), ('achievements', 'earned_achievements'),
     ('learning_tracks', 'grammar_course_state'), ('learning_tracks', 'grammar_lesson_progress'),
     ('learning_tracks', 'grammar_attempts'), ('grammar_attempts', 'grammar_answers')]
b = ''
for a, c in R:
    x1, y1, x2, y2 = anchor(a, c)
    b += f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="#8B91A8" stroke-width="1.6" marker-end="url(#a)"/>'
# app_profile -> earned_achievements goes over achievements: draw around above
b += '<path d="M 395 20 L 395 8 L 915 8 L 915 18" fill="none" stroke="#8B91A8" stroke-width="1.6" marker-end="url(#a)"/>'
for n, (x, y, lines) in T.items():
    f, s = col(n)
    b += box(x, y, W, H, f, s, n, lines, tsize=13.5)
b += f'<text x="20" y="870" font-size="12" fill="#5F657B" {F}>Ok, yabancı anahtarın gösterdiği tabloya doğru değil, “bir → çok” yönünde çizildi: bir kayıt, ok ucundaki tablodaki birçok kaydın sahibidir.</text>'
open(out + '/erd.svg', 'w', encoding='utf-8').write(svg(1050, 885, b))
print('ok')
