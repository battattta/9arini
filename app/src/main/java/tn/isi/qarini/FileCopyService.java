package tn.isi.qarini;

import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.IBinder;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class FileCopyService extends Service {
    static final String ACTION_STATUS = "tn.isi.qarini.FILE_COPY_STATUS";
    static final String EXTRA_SOURCE_URI = "source_uri";
    static final String EXTRA_DESTINATION_URI = "destination_uri";
    static final String EXTRA_STATUS = "status";
    static final int STATUS_STARTED = 1;
    static final int STATUS_SUCCEEDED = 2;
    static final int STATUS_FAILED = 3;

    private static final String TAG = "9ariniFileCopy";
    private ExecutorService executor;

    @Override
    public void onCreate() {
        super.onCreate();
        executor = Executors.newSingleThreadExecutor();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String sourceValue = intent == null ? null :
                intent.getStringExtra(EXTRA_SOURCE_URI);
        String destinationValue = intent == null ? null :
                intent.getStringExtra(EXTRA_DESTINATION_URI);
        if (sourceValue == null || destinationValue == null) {
            Log.e(TAG, "File copy request is missing a source or destination.");
            sendStatus(STATUS_FAILED);
            stopSelf(startId);
            return START_NOT_STICKY;
        }

        Uri source = Uri.parse(sourceValue);
        Uri destination = Uri.parse(destinationValue);
        sendStatus(STATUS_STARTED);
        executor.execute(() -> {
            try {
                copyFile(source, destination);
                sendStatus(STATUS_SUCCEEDED);
            } catch (IOException | SecurityException exception) {
                Log.e(TAG, "Could not copy the selected file.", exception);
                sendStatus(STATUS_FAILED);
            } finally {
                stopSelf(startId);
            }
        });
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        if (executor != null) {
            executor.shutdown();
        }
        super.onDestroy();
    }

    private void copyFile(Uri source, Uri destination) throws IOException {
        try (InputStream input = openSource(source);
             OutputStream output = getContentResolver().openOutputStream(destination, "w")) {
            if (output == null) {
                throw new IOException("The selected destination could not be opened.");
            }
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
        }
    }

    private InputStream openSource(Uri source) throws IOException {
        if ("qarini-sample".equals(source.getScheme())) {
            String assetName = source.getLastPathSegment();
            if (!"ds_web_semantique_2023.pdf".equals(assetName) &&
                    !"exam_entrepots_donnees_2023.pdf".equals(assetName)) {
                throw new IOException("Unrecognized bundled sample PDF.");
            }
            return getAssets().open("samples/" + assetName);
        }
        InputStream input = getContentResolver().openInputStream(source);
        if (input == null) {
            throw new IOException("The selected source file could not be opened.");
        }
        return input;
    }

    private void sendStatus(int status) {
        Intent update = new Intent(ACTION_STATUS);
        update.setPackage(getPackageName());
        update.putExtra(EXTRA_STATUS, status);
        sendBroadcast(update);
    }
}
