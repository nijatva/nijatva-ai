package com.nijatva.ai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.nijatva.signature.SignatureTheme;

/**
 * Endpoint, model name and key. The key is encrypted with a key held in AndroidKeyStore and
 * sent only to the endpoint typed here — there is no Nijatva server in between.
 */
public class ApiKeyActivity extends Activity {

    private EditText baseUrlField;
    private EditText modelField;
    private EditText keyField;
    private TextView status;
    private LinearLayout presetRow;
    private LinearLayout providerRow;
    private TextView cleartextWarning;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SignatureTheme.applyTo(this);
        setContentView(buildScreen());
        load();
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
        header.addView(Ui.title(this, getString(R.string.cloud_title), 21f));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 20), Ui.dp(this, 6), Ui.dp(this, 20), Ui.dp(this, 28));
        scroll.addView(content, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        providerRow = new LinearLayout(this);
        providerRow.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(providerRow);

        TextView intro = Ui.label(this, getString(R.string.cloud_intro));
        intro.setTextSize(13f);
        intro.setLineSpacing(Ui.dp(this, 3), 1f);
        content.addView(intro);

        content.addView(field(getString(R.string.field_base_url), false, R.string.field_base_url_hint,
                EnginePrefs.DEFAULT_BASE_URL));
        content.addView(field(getString(R.string.field_model), false, R.string.field_model_hint,
                EnginePrefs.DEFAULT_CLOUD_MODEL));

        presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams presetParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        presetParams.topMargin = Ui.dp(this, 8);
        content.addView(presetRow, presetParams);
        content.addView(field(getString(R.string.field_key), true, R.string.field_key_hint, ""));

        cleartextWarning = Ui.label(this, getString(R.string.cleartext_warning));
        cleartextWarning.setTextColor(0xFFD9822B);
        cleartextWarning.setTextSize(13f);
        cleartextWarning.setVisibility(View.GONE);
        LinearLayout.LayoutParams warningParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        warningParams.topMargin = Ui.dp(this, 10);
        content.addView(cleartextWarning, warningParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionParams = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        actionParams.topMargin = Ui.dp(this, 16);

        TextView save = Ui.primaryButton(this, getString(R.string.save));
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
                Toast.makeText(ApiKeyActivity.this, R.string.saved, Toast.LENGTH_SHORT).show();
            }
        });
        actions.addView(save);

        TextView test = Ui.ghostButton(this, getString(R.string.test_connection));
        LinearLayout.LayoutParams testParams = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        testParams.leftMargin = Ui.dp(this, 8);
        test.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                test();
            }
        });
        actions.addView(test, testParams);
        content.addView(actions, actionParams);

        status = Ui.label(this, "");
        status.setTextSize(13f);
        status.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams statusParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = Ui.dp(this, 14);
        content.addView(status, statusParams);

        TextView note = Ui.label(this, getString(R.string.key_note));
        note.setTextSize(13f);
        note.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams noteParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        noteParams.topMargin = Ui.dp(this, 18);
        content.addView(note, noteParams);

        root.addView(scroll);
        return root;
    }

    private View field(String label, boolean secret, int hintRes, String defaultValue) {
        LinearLayout group = new LinearLayout(this);
        group.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams params = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 14);

        TextView labelView = Ui.label(this, label);
        labelView.setTextSize(13f);
        group.addView(labelView);

        EditText input = new EditText(this);
        input.setHint(hintRes);
        input.setHintTextColor(SignatureTheme.muted(this));
        input.setTextColor(SignatureTheme.onSurface(this));
        input.setTextSize(15f);
        input.setSingleLine(true);
        input.setInputType(secret
                ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setBackground(Ui.outlined(this, SignatureTheme.surface(this),
                SignatureTheme.hairline(this), 12));
        input.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        input.setText(defaultValue);
        LinearLayout.LayoutParams inputParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        inputParams.topMargin = Ui.dp(this, 6);
        group.addView(input, inputParams);

        if (secret) {
            keyField = input;
        } else if (baseUrlField == null) {
            baseUrlField = input;
        } else {
            modelField = input;
        }
        group.setLayoutParams(params);
        return group;
    }

    /** Saved endpoints, one tap to switch, long-press to remove. */
    private void renderProviders() {
        if (providerRow == null) {
            return;
        }
        providerRow.removeAllViews();
        final java.util.List<Providers.Profile> profiles = Providers.all(this);
        final String activeId = Providers.active(this).id;

        for (final Providers.Profile profile : profiles) {
            TextView chip = Ui.pill(this, profile.name, profile.id.equals(activeId));
            chip.setTextSize(12f);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.rightMargin = Ui.dp(this, 6);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Providers.setActive(ApiKeyActivity.this, profile.id);
                    load();
                }
            });
            chip.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    confirmRemove(profile);
                    return true;
                }
            });
            providerRow.addView(chip, params);
        }

        TextView add = Ui.pill(this, "+ " + getString(R.string.provider_new), false);
        add.setTextSize(12f);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                choosePreset();
            }
        });
        providerRow.addView(add);
    }

    private void choosePreset() {
        final String[] names = new String[Providers.PRESETS.length];
        for (int i = 0; i < Providers.PRESETS.length; i++) {
            names[i] = Providers.PRESETS[i][0];
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.provider_new)
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String[] preset = Providers.PRESETS[which];
                        Providers.add(ApiKeyActivity.this, preset[0], preset[1], preset[2]);
                        load();
                    }
                })
                .show();
    }

    private void confirmRemove(final Providers.Profile profile) {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.provider_remove_ask, profile.name))
                .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Providers.remove(ApiKeyActivity.this, profile.id);
                        load();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** The exact ids for the host in the Base URL, so a display name never has to be guessed. */
    private void renderPresets() {
        if (presetRow == null) {
            return;
        }
        presetRow.removeAllViews();
        String host = baseUrlField.getText().toString().toLowerCase(java.util.Locale.ROOT);
        String[] models;
        if (host.contains("sarvam.ai")) {
            models = new String[]{"sarvam-105b", "sarvam-105b-conversations", "glm5.3-flash", "gemma4"};
        } else if (host.contains("openai.com")) {
            models = new String[]{"gpt-4o-mini", "gpt-4o"};
        } else if (host.contains("openrouter.ai")) {
            models = new String[]{"openai/gpt-4o-mini"};
        } else {
            models = new String[0];
        }
        for (final String model : models) {
            TextView chip = Ui.pill(this, model, model.equalsIgnoreCase(
                    EnginePrefs.normaliseModel(modelField.getText().toString())));
            chip.setTextSize(11f);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.rightMargin = Ui.dp(this, 6);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    modelField.setText(model);
                    renderPresets();
                }
            });
            presetRow.addView(chip, params);
        }
    }

    private void load() {
        baseUrlField.setText(EnginePrefs.baseUrl(this));
        modelField.setText(EnginePrefs.cloudModel(this));
        String key = EnginePrefs.apiKey(this);
        keyField.setText(key == null ? "" : key);
        updateWarning();
        renderProviders();
        renderPresets();
        baseUrlField.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                renderPresets();
            }
        });
    }

    private void updateWarning() {
        boolean cleartext = baseUrlField.getText().toString().trim().toLowerCase().startsWith("http://");
        cleartextWarning.setVisibility(cleartext ? View.VISIBLE : View.GONE);
    }

    private void save() {
        EnginePrefs.setBaseUrl(this, baseUrlField.getText().toString());
        EnginePrefs.setCloudModel(this, modelField.getText().toString());
        modelField.setText(EnginePrefs.cloudModel(this));
        EnginePrefs.setApiKey(this, keyField.getText().toString());
        EnginePrefs.setEngine(this, EnginePrefs.CLOUD);
        updateWarning();
    }

    private void test() {
        save();
        status.setTextColor(SignatureTheme.muted(this));
        status.setText(R.string.test_running);
        new Thread(new Runnable() {
            @Override
            public void run() {
                String report = new CloudAssistant(ApiKeyActivity.this).diagnose();
                final boolean ok = report.contains("http      2");
                final String text = report;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        status.setTextColor(ok ? SignatureTheme.accent(ApiKeyActivity.this) : 0xFFD9822B);
                        status.setText(text);
                    }
                });
            }
        }).start();
    }
}
