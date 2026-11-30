package com.nijatva.ai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.nijatva.signature.SignatureTheme;

import java.io.File;

/**
 * Download, verify, keep or delete. The hash is checked before a model is allowed into
 * private storage, so a half-downloaded or substituted file never gets loaded.
 */
public class ModelsActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout list;
    private boolean verifying;

    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            if (anyRunning()) {
                render();
                handler.postDelayed(this, 900);
            } else {
                render();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SignatureTheme.applyTo(this);
        setContentView(buildScreen());
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
        handler.removeCallbacks(poll);
        handler.postDelayed(poll, 900);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(poll);
    }

    private View buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(SignatureTheme.background(this));
        root.setFitsSystemWindows(true);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 10));
        header.addView(Ui.title(this, getString(R.string.models_title), 21f));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 20), Ui.dp(this, 6), Ui.dp(this, 20), Ui.dp(this, 28));
        scroll.addView(list, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll);
        return root;
    }

    // ------------------------------------------------------------------- render

    private void render() {
        if (list == null) {
            return;
        }
        list.removeAllViews();

        TextView intro = Ui.label(this, getString(R.string.models_intro));
        intro.setTextSize(13f);
        intro.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams introParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        introParams.bottomMargin = Ui.dp(this, 14);
        list.addView(intro, introParams);

        LinearLayout discover = Ui.card(this);
        LinearLayout.LayoutParams discoverParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        discoverParams.bottomMargin = Ui.dp(this, 12);
        discover.setOrientation(LinearLayout.HORIZONTAL);
        discover.setGravity(Gravity.CENTER_VERTICAL);
        TextView discoverTitle = Ui.title(this, getString(R.string.discover), 16f);
        discover.addView(discoverTitle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView discoverChevron = Ui.label(this, "\u203A");
        discoverChevron.setTextSize(18f);
        discover.addView(discoverChevron);
        discover.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ModelsActivity.this, DiscoverActivity.class));
            }
        });
        list.addView(discover, discoverParams);

        for (final ModelCatalog.Model model : ModelCatalog.all()) {
            list.addView(card(model));
        }

        TextView note = Ui.label(this, getString(R.string.models_note));
        note.setTextSize(13f);
        note.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams noteParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        noteParams.topMargin = Ui.dp(this, 16);
        list.addView(note, noteParams);
    }

    private View card(final ModelCatalog.Model model) {
        LinearLayout card = Ui.card(this);
        LinearLayout.LayoutParams params = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 10);

        boolean ready = ModelStore.isReady(this, model);
        boolean inUse = model.id.equals(EnginePrefs.onDeviceModel(this));
        long downloadId = EnginePrefs.downloadId(this, model.id);
        ModelDownloader.Status status = downloadId == ModelDownloader.UNKNOWN
                ? null : ModelDownloader.status(this, downloadId);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = Ui.title(this, model.label, 16f);
        head.addView(title);

        View spacer = new View(this);
        head.addView(spacer, Ui.lp(0, 1, 1f));

        if (inUse) {
            TextView badge = Ui.label(this, getString(R.string.model_in_use));
            badge.setTextColor(SignatureTheme.accent(this));
            badge.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            head.addView(badge);
        }
        card.addView(head);

        TextView purpose = Ui.label(this, purposeFor(model));
        purpose.setTextSize(11f);
        purpose.setTextColor(SignatureTheme.accent(this));
        LinearLayout.LayoutParams purposeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        purposeParams.topMargin = Ui.dp(this, 2);
        card.addView(purpose, purposeParams);

        TextView note = Ui.label(this, model.note);
        note.setTextSize(13f);
        LinearLayout.LayoutParams noteParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        noteParams.topMargin = Ui.dp(this, 6);
        card.addView(note, noteParams);

        String state;
        if (ready) {
            state = getString(R.string.model_downloaded) + " · " + ModelStore.humanSize(model.bytes);
        } else if (verifying) {
            state = getString(R.string.model_verifying);
        } else if (status != null && status.isRunning()) {
            long total = status.total > 0 ? status.total : model.bytes;
            int percent = (int) Math.min(100, (status.downloaded * 100) / Math.max(1, total));
            state = getString(R.string.model_downloading) + " " + percent + "% · "
                    + ModelStore.humanSize(status.downloaded) + " / " + ModelStore.humanSize(total);
        } else if (status != null && status.isFailed()) {
            state = getString(R.string.model_failed);
        } else {
            state = getString(R.string.model_not_downloaded) + " · " + ModelStore.humanSize(model.bytes);
        }
        TextView stateView = Ui.label(this, state);
        stateView.setTextSize(13f);
        stateView.setTextColor(ready ? SignatureTheme.accent(this) : SignatureTheme.muted(this));
        LinearLayout.LayoutParams stateParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        stateParams.topMargin = Ui.dp(this, 8);
        card.addView(stateView, stateParams);

        boolean fits = RuntimeLoader.fits(this, model);
        TextView fitView = Ui.label(this, fits
                ? getString(R.string.model_fits)
                : getString(R.string.model_too_big,
                RuntimeLoader.gb(RuntimeLoader.totalRam(this)),
                RuntimeLoader.gb(model.ramBytes)));
        fitView.setTextSize(12f);
        fitView.setTextColor(fits ? SignatureTheme.muted(this) : 0xFFD9822B);
        LinearLayout.LayoutParams fitParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fitParams.topMargin = Ui.dp(this, 4);
        card.addView(fitView, fitParams);

        if (model.licenceUrl != null && !model.licenceUrl.isEmpty()) {
            TextView licence = Ui.label(this, getString(R.string.licence_line, model.licenceName));
            licence.setTextSize(12f);
            LinearLayout.LayoutParams licenceParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            licenceParams.topMargin = Ui.dp(this, 6);
            card.addView(licence, licenceParams);
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsParams = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsParams.topMargin = Ui.dp(this, 12);

        if (ready) {
            TextView use = Ui.ghostButton(this, getString(R.string.model_use));
            use.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    EnginePrefs.setOnDeviceModel(ModelsActivity.this, model.id);
                    EnginePrefs.setEngine(ModelsActivity.this, EnginePrefs.ON_DEVICE);
                    RuntimeLoader.install(ModelsActivity.this);
                    render();
                    Toast.makeText(ModelsActivity.this, R.string.model_now_in_use, Toast.LENGTH_SHORT).show();
                }
            });
            actions.addView(use);

            TextView delete = Ui.ghostButton(this, getString(R.string.delete));
            LinearLayout.LayoutParams deleteParams = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            deleteParams.leftMargin = Ui.dp(this, 8);
            delete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    confirmDelete(model);
                }
            });
            actions.addView(delete, deleteParams);
        } else if (status != null && status.isRunning()) {
            TextView cancel = Ui.ghostButton(this, getString(R.string.model_cancel));
            cancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ModelDownloader.cancel(ModelsActivity.this, EnginePrefs.downloadId(ModelsActivity.this, model.id));
                    EnginePrefs.setDownloadId(ModelsActivity.this, model.id, ModelDownloader.UNKNOWN);
                    render();
                }
            });
            actions.addView(cancel);
        } else {
            TextView download = Ui.primaryButton(this, getString(R.string.model_download));
            download.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    start(model);
                }
            });
            actions.addView(download);
        }

        card.addView(actions, actionsParams);
        card.setLayoutParams(params);
        return card;
    }

    /** What this model is actually for, in four words. */
    private String purposeFor(ModelCatalog.Model model) {
        if ("indus11".equals(model.id)) {
            return getString(R.string.purpose_hindi);
        }
        if ("smollm360".equals(model.id)) {
            return getString(R.string.purpose_smallest);
        }
        if ("qwen05".equals(model.id)) {
            return getString(R.string.purpose_balanced);
        }
        if ("qwen15".equals(model.id)) {
            return getString(R.string.purpose_quality);
        }
        return getString(R.string.purpose_custom);
    }

    // ------------------------------------------------------------------ actions

    private void start(final ModelCatalog.Model model) {
        if (!EnginePrefs.licenceAccepted(this, model.id)) {
            showLicence(model);
            return;
        }
        enqueue(model);
    }

    /** The model carries its own terms; they are shown once, and opening them is one tap. */
    private void showLicence(final ModelCatalog.Model model) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.licence_title)
                .setMessage(getString(R.string.licence_ask, model.label) + "\n\n" + model.licenceName)
                .setPositiveButton(R.string.licence_open, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(model.licenceUrl)));
                        } catch (Exception ignored) {
                            Toast.makeText(ModelsActivity.this, R.string.licence_no_browser, Toast.LENGTH_LONG).show();
                        }
                    }
                })
                .setNeutralButton(R.string.licence_accept, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        EnginePrefs.acceptLicence(ModelsActivity.this, model.id);
                        enqueue(model);
                    }
                })
                .setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Toast.makeText(ModelsActivity.this, R.string.licence_declined, Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void enqueue(ModelCatalog.Model model) {
        long id = ModelDownloader.enqueue(this, model);
        if (id == ModelDownloader.UNKNOWN) {
            Toast.makeText(this, R.string.model_failed, Toast.LENGTH_LONG).show();
            return;
        }
        EnginePrefs.setDownloadId(this, model.id, id);
        render();
        handler.removeCallbacks(poll);
        handler.postDelayed(poll, 900);
    }

    private void confirmDelete(final ModelCatalog.Model model) {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.model_delete_ask, model.label))
                .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        ModelStore.delete(ModelsActivity.this, model);
                        if (model.id.startsWith("custom-")) {
                            ModelCatalog.removeCustom(ModelsActivity.this, model.id);
                        }
                        render();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private boolean anyRunning() {
        for (ModelCatalog.Model model : ModelCatalog.all()) {
            long id = EnginePrefs.downloadId(this, model.id);
            if (id == ModelDownloader.UNKNOWN || ModelStore.isReady(this, model)) {
                continue;
            }
            ModelDownloader.Status status = ModelDownloader.status(this, id);
            if (status.isRunning()) {
                return true;
            }
            if (status.isDone() && !verifying) {
                finishDownload(model);
                return true;
            }
        }
        return false;
    }

    /** Verify off the main thread, then move into private storage. */
    private void finishDownload(final ModelCatalog.Model model) {
        verifying = true;
        render();
        final File staged = ModelDownloader.staged(this, model);
        final File target = ModelStore.file(this, model);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean ok = ModelStore.verify(staged, model.sha256)
                        && ModelStore.move(staged, target);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        verifying = false;
                        EnginePrefs.setDownloadId(ModelsActivity.this, model.id, ModelDownloader.UNKNOWN);
                        if (ok) {
                            EnginePrefs.setOnDeviceModel(ModelsActivity.this, model.id);
                            RuntimeLoader.install(ModelsActivity.this);
                            Toast.makeText(ModelsActivity.this, R.string.model_ready, Toast.LENGTH_LONG).show();
                        } else {
                            ModelStore.delete(ModelsActivity.this, model);
                            Toast.makeText(ModelsActivity.this, R.string.model_hash_failed, Toast.LENGTH_LONG).show();
                        }
                        render();
                    }
                });
            }
        }).start();
    }
}
