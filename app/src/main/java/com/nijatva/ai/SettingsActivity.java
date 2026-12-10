package com.nijatva.ai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.nijatva.signature.Signature;
import com.nijatva.signature.SignatureTheme;

/** Grouped cards, one switch, and nothing that does not do something. */
public class SettingsActivity extends Activity {

    private Store store;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SignatureTheme.applyTo(this);
        store = new Store(this);
        setContentView(buildScreen());
    }

    private View buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(SignatureTheme.background(this));
        root.setFitsSystemWindows(true);
        root.addView(topBar());

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 28));

        content.addView(identityCard());
        content.addView(engineCard());
        content.addView(appearanceCard());
        content.addView(dataCard());
        content.addView(aboutCard());
        content.addView(footer());

        scroll.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll);
        return root;
    }

    private View topBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 8));

        TextView back = new TextView(this);
        back.setText("\u2190");
        back.setTextSize(22f);
        back.setTextColor(SignatureTheme.onSurface(this));
        back.setGravity(Gravity.CENTER);
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(back);

        bar.addView(Ui.title(this, getString(R.string.settings_title), 20f));
        return bar;
    }

    // -------------------------------------------------------------------- cards

    private View identityCard() {
        LinearLayout card = Ui.card(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 12);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);

        int accent = SignatureTheme.accent(this);
        TextView avatar = new TextView(this);
        avatar.setText("AI");
        avatar.setTextSize(15f);
        avatar.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        avatar.setTextColor(accent);
        avatar.setGravity(Gravity.CENTER);
        GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(SignatureTheme.soft(accent, 0x33));
        avatar.setBackground(disc);
        card.addView(avatar, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textParams.leftMargin = Ui.dp(this, 14);
        texts.addView(Ui.title(this, getString(R.string.app_name), 17f));
        TextView packageLine = Ui.label(this, "com.nijatva.ai · v0.28.0");
        packageLine.setTextSize(12f);
        LinearLayout.LayoutParams packageParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        packageParams.topMargin = Ui.dp(this, 2);
        texts.addView(packageLine, packageParams);
        card.addView(texts, textParams);

        TextView badge = Ui.pill(this, EngineRouter.shortLabel(this), true);
        badge.setTextSize(11f);
        card.addView(badge);

        card.setLayoutParams(params);
        return card;
    }

    private View engineCard() {
        LinearLayout card = Ui.card(this);
        card.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 12);
        card.setLayoutParams(params);

        card.addView(row(getString(R.string.engine_title), EngineRouter.label(this),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, EngineActivity.class));
                    }
                }));
        card.addView(divider());
        ModelCatalog.Model model = ModelCatalog.byId(EnginePrefs.onDeviceModel(this));
        card.addView(row(getString(R.string.models_title), model.label,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, ModelsActivity.class));
                    }
                }));
        card.addView(divider());
        card.addView(fastRow());
        card.addView(divider());
        card.addView(row(getString(R.string.compose_shell), "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this,
                        ai.nijatva.app.MainActivity.class));
            }
        }));
        card.addView(divider());
        card.addView(row(getString(R.string.studio), "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, StudioActivity.class));
            }
        }));
        card.addView(divider());
        card.addView(row(getString(R.string.indus_title), "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, IndusActivity.class));
            }
        }));
        card.addView(divider());
        card.addView(row(getString(R.string.image_title), "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, ImageActivity.class));
            }
        }));
        card.addView(divider());
        card.addView(row(getString(R.string.usage), "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, UsageActivity.class));
            }
        }));
        card.addView(divider());
        card.addView(row(getString(R.string.instructions), "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editInstructions();
            }
        }));
        card.addView(divider());
        card.addView(row(getString(R.string.check_model), "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkModel();
            }
        }));
        card.addView(divider());
        card.addView(row(getString(R.string.cloud_title),
                EnginePrefs.hasApiKey(this) ? getString(R.string.key_saved) : getString(R.string.key_missing),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, ApiKeyActivity.class));
                    }
                }));
        return card;
    }

    /** A real switch: it changes the request body, not just a preference. */
    private View fastRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(R.string.fast_answers);
        title.setTextSize(15f);
        title.setTextColor(SignatureTheme.onSurface(this));
        texts.addView(title);
        TextView note = Ui.label(this, getString(R.string.fast_answers_note));
        note.setTextSize(12f);
        texts.addView(note);
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        android.widget.Switch toggle = new android.widget.Switch(this);
        toggle.setChecked(EnginePrefs.fastAnswers(this));
        toggle.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                EnginePrefs.setFastAnswers(SettingsActivity.this, isChecked);
            }
        });
        row.addView(toggle);
        return row;
    }

    private View appearanceCard() {
        LinearLayout card = Ui.card(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 12);
        card.setLayoutParams(params);

        TextView label = Ui.label(this, getString(R.string.appearance));
        label.setTextSize(12f);
        card.addView(label);

        LinearLayout segmented = new LinearLayout(this);
        segmented.setOrientation(LinearLayout.HORIZONTAL);
        segmented.setBackground(Ui.outlined(this, 0x00000000, SignatureTheme.hairline(this), 20));
        segmented.setPadding(Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3));
        LinearLayout.LayoutParams segmentParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        segmentParams.topMargin = Ui.dp(this, 10);

        segmented.addView(segment(getString(R.string.appearance_light), SignatureTheme.LIGHT));
        segmented.addView(segment(getString(R.string.appearance_dark), SignatureTheme.DARK));
        segmented.addView(segment(getString(R.string.appearance_system), SignatureTheme.SYSTEM));
        card.addView(segmented, segmentParams);

        TextView more = Ui.label(this, getString(R.string.more_themes));
        more.setTextSize(12f);
        more.setTextColor(SignatureTheme.accent(this));
        more.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 2));
        more.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(Signature.appearance(SettingsActivity.this));
            }
        });
        card.addView(more);
        return card;
    }

    private View segment(String text, final int themeValue) {
        final boolean selected = SignatureTheme.theme(this) == themeValue;
        TextView cell = new TextView(this);
        cell.setText(selected ? "\u2713 " + text : text);
        cell.setTextSize(13f);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
        cell.setTextColor(selected ? SignatureTheme.accent(this) : SignatureTheme.muted(this));
        cell.setTypeface(Typeface.DEFAULT, selected ? Typeface.BOLD : Typeface.NORMAL);
        if (selected) {
            cell.setBackground(Ui.fill(this, SignatureTheme.soft(SignatureTheme.accent(this), 0x22), 17));
        }
        cell.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        cell.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SignatureTheme.setTheme(SettingsActivity.this, themeValue);
                recreate();
            }
        });
        return cell;
    }

    private View dataCard() {
        LinearLayout card = Ui.card(this);
        card.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 12);
        card.setLayoutParams(params);

        TextView label = Ui.label(this, getString(R.string.data_section));
        label.setTextSize(12f);
        label.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 2));
        card.addView(label);

        card.addView(row(getString(R.string.history_title),
                getString(R.string.history_count, store.list().size()),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, HistoryActivity.class));
                    }
                }));
        card.addView(divider());

        View clear = row(getString(R.string.clear_history), "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClear();
            }
        });
        ((TextView) ((LinearLayout) clear).getChildAt(0)).setTextColor(0xFFD9822B);
        card.addView(clear);
        return card;
    }

    private View aboutCard() {
        LinearLayout card = Ui.card(this);
        card.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView label = Ui.label(this, getString(R.string.about_section));
        label.setTextSize(12f);
        label.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 2));
        card.addView(label);

        card.addView(row(getString(R.string.how_it_works), "", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(SettingsActivity.this)
                        .setTitle(R.string.how_it_works)
                        .setMessage(R.string.how_it_works_body)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
            }
        }));
        card.addView(divider());
        card.addView(row(getString(R.string.developer), Signature.NAME, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(Signature.developer(SettingsActivity.this));
            }
        }));
        return card;
    }

    private View footer() {
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.VERTICAL);
        footer.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 18);

        TextView suite = Ui.label(this, getString(R.string.suite_line));
        suite.setTextSize(12f);
        suite.setGravity(Gravity.CENTER);
        suite.setLineSpacing(Ui.dp(this, 3), 1f);
        footer.addView(suite);

        TextView version = Ui.label(this, "0.28.0 (36)");
        version.setTypeface(Typeface.MONOSPACE);
        version.setTextSize(11f);
        version.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams versionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        versionParams.topMargin = Ui.dp(this, 10);
        footer.addView(version, versionParams);

        footer.setLayoutParams(params);
        return footer;
    }

    // -------------------------------------------------------------------- parts

    private View row(String title, String value, View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        row.setOnClickListener(listener);

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(15f);
        titleView.setTextColor(SignatureTheme.onSurface(this));
        row.addView(titleView, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (value != null && !value.isEmpty()) {
            TextView valueView = Ui.label(this, value);
            valueView.setTextSize(13f);
            valueView.setMaxWidth(Ui.dp(this, 170));
            valueView.setMaxLines(1);
            row.addView(valueView);
        }

        TextView chevron = Ui.label(this, "\u203A");
        chevron.setTextSize(18f);
        chevron.setPadding(Ui.dp(this, 10), 0, 0, 0);
        row.addView(chevron);
        return row;
    }

    private View divider() {
        View line = new View(this);
        line.setBackgroundColor(SignatureTheme.hairline(this));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 1)));
        params.leftMargin = Ui.dp(this, 16);
        line.setLayoutParams(params);
        return line;
    }

    /** The one thing a user can change that makes every answer better. */
    private void editInstructions() {
        final EditText field = new EditText(this);
        field.setText(EnginePrefs.customInstructions(this));
        field.setHint(R.string.instructions_hint);
        field.setHintTextColor(SignatureTheme.muted(this));
        field.setTextColor(SignatureTheme.onSurface(this));
        field.setMinLines(4);
        field.setMaxLines(8);
        field.setGravity(Gravity.TOP | Gravity.START);
        field.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));

        new AlertDialog.Builder(this)
                .setTitle(R.string.instructions)
                .setMessage(R.string.instructions_note)
                .setView(field)
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        EnginePrefs.setCustomInstructions(SettingsActivity.this,
                                field.getText().toString());
                        Toast.makeText(SettingsActivity.this, R.string.saved, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** One real request, reported in plain lines — so "is it working?" has an answer. */
    private void checkModel() {
        Toast.makeText(this, R.string.checking, Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String report;
                if (EnginePrefs.engine(SettingsActivity.this) == EnginePrefs.CLOUD) {
                    report = new CloudAssistant(SettingsActivity.this).diagnose();
                } else if (EnginePrefs.engine(SettingsActivity.this) == EnginePrefs.ON_DEVICE) {
                    ModelCatalog.Model model = ModelCatalog.byId(EnginePrefs.onDeviceModel(SettingsActivity.this));
                    report = "engine    on-device\nmodel     " + model.label
                            + "\ndownloaded " + (ModelStore.isReady(SettingsActivity.this, model) ? "yes" : "no")
                            + "\nruntime   " + (OnDeviceRuntime.Registry.current() == null ? "not linked" : "ready");
                } else {
                    report = "engine    rules\nnetwork   not used\nstate     ready";
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        new AlertDialog.Builder(SettingsActivity.this)
                                .setTitle(R.string.check_model)
                                .setMessage(report)
                                .setPositiveButton(android.R.string.ok, null)
                                .show();
                    }
                });
            }
        }).start();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.clear_history_ask)
                .setPositiveButton(R.string.clear, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.clear();
                        Toast.makeText(SettingsActivity.this, R.string.history_cleared, Toast.LENGTH_SHORT).show();
                        recreate();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
