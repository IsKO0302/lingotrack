package com.lingotrack.ui;

import java.util.function.Consumer;
import org.springframework.beans.factory.config.InstantiationAwareBeanPostProcessor;

/**
 * Tells the first screen what Spring is really doing. Spring shows every object it creates to this class: when the
 * data source is being created, the database is opened and migrated; after it, the services read their resources.
 */
final class StartupProgress implements InstantiationAwareBeanPostProcessor {

    private static final String DATABASE = "dataSource";

    private final Consumer<StartupStage> listener;
    private StartupStage reached = StartupStage.PREPARING;

    StartupProgress(Consumer<StartupStage> listener) {
        this.listener = listener;
    }

    @Override
    public Object postProcessBeforeInstantiation(Class<?> beanClass, String beanName) {
        if (DATABASE.equals(beanName)) {
            reach(StartupStage.DATABASE);
        }
        return null;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (DATABASE.equals(beanName)) {
            reach(StartupStage.RESOURCES);
        }
        return bean;
    }

    /** Called on the thread of Spring: the listener moves it to the window itself. */
    private void reach(StartupStage stage) {
        if (stage.compareTo(reached) > 0) {
            reached = stage;
            listener.accept(stage);
        }
    }
}
