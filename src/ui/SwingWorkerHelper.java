package ui;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.net.ConnectException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class SwingWorkerHelper {

    private SwingWorkerHelper() {
    }

    public static <T> void executer(Component parent, Callable<T> task, Consumer<T> onSuccess, Runnable onFinally) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    String message;
                    if (cause instanceof ConnectException) {
                        message = "Impossible de se connecter au serveur (localhost:5000).\nDémarrez d'abord ReservationServer.";
                    } else {
                        message = "Erreur de communication avec le serveur : " + cause.getMessage();
                    }
                    JOptionPane.showMessageDialog(
                            parent,
                            message,
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE
                    );
                } finally {
                    if (onFinally != null) {
                        onFinally.run();
                    }
                }
            }
        }.execute();
    }
}
