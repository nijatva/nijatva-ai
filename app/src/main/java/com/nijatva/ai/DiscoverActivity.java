package com.nijatva.ai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.nijatva.signature.SignatureTheme;

import java.util.List;

/**
 * Discover: search Hugging Face for GGUF repositories, look inside one, and add a file to Models.
 *
 * <p>Adding never downloads anything by itself — the model lands in Models, where its licence is
 * shown and the download starts only after that.
 */
public class DiscoverActivity extends Activity {

    private LinearLayout listView;
    private EditText search;
    private TextView status;
    private int searchToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SignatureTheme.applyTo(this);
        setContentView(buildScreen());
        runSearch();
    }

    private View buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(SignatureTheme.background(this));
        root.setFitsSystemWindows(true);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 6));

        TextView back = new TextView(this);
        back.setText("\u2190");
        back.setTextSize(22f);
        back.setTextColor(SignatureTheme.onSurface(this));
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(back);
        bar.addView(Ui.title(this, getString(R.string.discover), 20f));
        root.addView(bar);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 8));

        search = new EditText(this);
        search.setHint(R.string.discover_hint);
        search.setHintTextColor(SignatureTheme.muted(this));
        search.setTextColor(SignatureTheme.onSurface(this));
        search.setTextSize(15f);
        search.setSingleLine(true);
        search.setBackground(Ui.outlined(this, SignatureTheme.surface(this),
                SignatureTheme.hairline(this), 22));
        search.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        search.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                runSearch();
                return true;
            }
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                runSearch();
            }
        });
        content.addView(search);

        status = Ui.label(this, "");
        status.setTextSize(12f);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = Ui.dp(this, 10);
        content.addView(status, statusParams);
        root.addView(content);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        listView = new LinearLayout(this);
        listView.setOrientation(LinearLayout.VERTICAL);
        listView.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 24));
        scroll.addView(listView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll);
        return root;
    }

    private void runSearch() {
        final String query = search.getText().toString();
        final int token = ++searchToken;
        status.setText(R.string.discover_searching);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<HfClient.Repo> repos;
                final String error;
                try {
                    repos = HfClient.search(query);
                    error = null;
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            status.setText(getString(R.string.discover_failed));
                        }
                    });
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (token != searchToken) {
                            return;
                        }
                        renderRepos(repos);
                    }
                });
            }
        }).start();
    }

    private void renderRepos(List<HfClient.Repo> repos) {
        listView.removeAllViews();
        status.setText(repos.isEmpty() ? getString(R.string.discover_empty)
                : getString(R.string.discover_count, repos.size()));
        for (final HfClient.Repo repo : repos) {
            LinearLayout card = Ui.card(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = Ui.dp(this, 8);

            TextView name = Ui.title(this, repo.id, 14f);
            card.addView(name);

            TextView meta = Ui.label(this, repo.downloads + " downloads");
            meta.setTextSize(12f);
            LinearLayout.LayoutParams metaParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            metaParams.topMargin = Ui.dp(this, 4);
            card.addView(meta, metaParams);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openRepo(repo.id);
                }
            });
            card.setLayoutParams(params);
            listView.addView(card);
        }
    }

    private void openRepo(final String repoId) {
        status.setText(R.string.discover_loading_files);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<HfClient.Gguf> files;
                try {
                    files = HfClient.files(repoId);
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            status.setText(getString(R.string.discover_failed));
                        }
                    });
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        showFiles(repoId, files);
                    }
                });
            }
        }).start();
    }

    private void showFiles(final String repoId, final List<HfClient.Gguf> files) {
        if (files.isEmpty()) {
            status.setText(R.string.discover_no_gguf);
            return;
        }
        String[] labels = new String[files.size()];
        for (int i = 0; i < files.size(); i++) {
            labels[i] = files.get(i).path + "  ·  " + ModelStore.humanSize(files.get(i).bytes);
        }
        new AlertDialog.Builder(this)
                .setTitle(repoId)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        add(repoId, files.get(which));
                    }
                })
                .show();
    }

    private void add(final String repoId, final HfClient.Gguf file) {
        long needed = Math.max(file.bytes * 3L, 1024L * 1024L * 1024L);
        if (!RuntimeLoader.fits(RuntimeLoader.totalRam(this), needed)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.model_too_big_title)
                    .setMessage(getString(R.string.model_too_big_ask,
                            RuntimeLoader.gb(RuntimeLoader.totalRam(this)),
                            RuntimeLoader.gb(needed)))
                    .setPositiveButton(R.string.add_anyway, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            addAnyway(repoId, file);
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            return;
        }
        addAnyway(repoId, file);
    }

    private void addAnyway(String repoId, HfClient.Gguf file) {
        String label = file.path.replace(".gguf", "");
        if (label.length() > 40) {
            label = label.substring(0, 40);
        }
        ModelCatalog.Model model = new ModelCatalog.Model(
                "custom-" + System.currentTimeMillis(),
                label,
                HfClient.downloadUrl(repoId, file.path),
                file.bytes,
                file.sha256 == null ? "" : file.sha256,
                ModelStore.humanSize(file.bytes) + " · " + repoId,
                Math.max(file.bytes * 3L, 1024L * 1024L * 1024L),
                ModelCatalog.CHATML,
                2048,
                "The model card on Hugging Face",
                "https://huggingface.co/" + repoId);
        ModelCatalog.addCustom(this, model);
        Toast.makeText(this, R.string.discover_added, Toast.LENGTH_LONG).show();
        startActivity(new Intent(this, ModelsActivity.class));
        finish();
    }
}
