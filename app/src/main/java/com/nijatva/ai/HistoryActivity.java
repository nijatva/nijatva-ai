package com.nijatva.ai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.nijatva.signature.SignatureTheme;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Everything the app has produced, newest first, read from the local file. */
public class HistoryActivity extends Activity {

    private Store store;
    private LinearLayout list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SignatureTheme.applyTo(this);
        store = new Store(this);
        setContentView(buildScreen());
        fill();
    }

    @Override
    protected void onResume() {
        super.onResume();
        fill();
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

        TextView title = Ui.title(this, getString(R.string.history_title), 21f);
        header.addView(title);

        View spacer = new View(this);
        header.addView(spacer, Ui.lp(0, 1, 1f));

        TextView clear = Ui.ghostButton(this, getString(R.string.clear_history));
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClear();
            }
        });
        header.addView(clear);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 20), Ui.dp(this, 6), Ui.dp(this, 20), Ui.dp(this, 24));
        scroll.addView(list, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll);
        return root;
    }

    private String modeLabel(String key) {
        Mode mode = Mode.fromKey(key);
        switch (mode) {
            case CHAT:
                return getString(R.string.mode_chat);
            case BULLETS:
                return getString(R.string.mode_bullets);
            case CLEAN:
                return getString(R.string.mode_clean);
            case SHORTEN:
                return getString(R.string.mode_shorten);
            case REPLY:
                return getString(R.string.mode_reply);
            case ACTIONS:
                return getString(R.string.mode_actions);
            case SUMMARISE:
            default:
                return getString(R.string.mode_summarise);
        }
    }

    private void fill() {
        list.removeAllViews();
        List<Store.Entry> entries = store.list();
        if (entries.isEmpty()) {
            TextView empty = Ui.label(this, getString(R.string.history_empty));
            empty.setTextSize(14f);
            empty.setLineSpacing(Ui.dp(this, 4), 1f);
            list.addView(empty);
            return;
        }

        SimpleDateFormat format = new SimpleDateFormat("d MMM, HH:mm", Locale.getDefault());
        for (final Store.Entry entry : entries) {
            LinearLayout card = Ui.card(this);
            LinearLayout.LayoutParams params = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = Ui.dp(this, 10);

            LinearLayout head = new LinearLayout(this);
            head.setOrientation(LinearLayout.HORIZONTAL);
            TextView modeView = Ui.label(this, modeLabel(entry.mode));
            modeView.setTextColor(SignatureTheme.accent(this));
            modeView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            head.addView(modeView);
            View spacer = new View(this);
            head.addView(spacer, Ui.lp(0, 1, 1f));
            head.addView(Ui.label(this, format.format(new Date(entry.at))));
            card.addView(head);

            TextView preview = new TextView(this);
            preview.setText(TextUtil.trimTo(entry.output, 240));
            preview.setTextColor(SignatureTheme.onSurface(this));
            preview.setTextSize(14f);
            preview.setLineSpacing(Ui.dp(this, 4), 1f);
            LinearLayout.LayoutParams previewParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            previewParams.topMargin = Ui.dp(this, 8);
            card.addView(preview, previewParams);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    open(entry);
                }
            });

            list.addView(card, params);
        }
    }

    private void open(final Store.Entry entry) {
        new AlertDialog.Builder(this)
                .setTitle(modeLabel(entry.mode))
                .setMessage(entry.output)
                .setPositiveButton(R.string.copy, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        android.content.ClipboardManager clipboard =
                                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText(
                                    getString(R.string.app_name), entry.output));
                            Toast.makeText(HistoryActivity.this, R.string.copied, Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNeutralButton(R.string.share, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType("text/plain");
                        send.putExtra(Intent.EXTRA_TEXT, entry.output);
                        startActivity(Intent.createChooser(send, getString(R.string.share)));
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.clear_history)
                .setPositiveButton(R.string.clear, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.clear();
                        fill();
                        Toast.makeText(HistoryActivity.this, R.string.history_cleared, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
