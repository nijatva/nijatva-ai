package com.nijatva.ai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.nijatva.signature.SignatureTheme;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** What the runs cost in time and text. No invented token counts, no invented money. */
public class UsageActivity extends Activity {

    private LinearLayout list;
    private Usage usage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SignatureTheme.applyTo(this);
        usage = new Usage(this);
        setContentView(buildScreen());
        render();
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
        back.setContentDescription(getString(R.string.back));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        bar.addView(back);
        bar.addView(Ui.title(this, getString(R.string.usage), 20f),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView clear = Ui.label(this, getString(R.string.clear));
        clear.setTextSize(13f);
        clear.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), 0, Ui.dp(this, 6));
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClear();
            }
        });
        bar.addView(clear);
        root.addView(bar);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 24));
        scroll.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll);
        return root;
    }

    private void render() {
        list.removeAllViews();
        List<Usage.Record> records = usage.all();
        Usage.Summary summary = Usage.summarise(records);

        LinearLayout totals = Ui.card(this);
        totals.addView(Ui.title(this, getString(R.string.usage_totals), 16f));
        totals.addView(line(getString(R.string.usage_runs, summary.runs, summary.failures)));
        totals.addView(line(getString(R.string.usage_average, summary.averageMs)));
        totals.addView(line(getString(R.string.usage_text, summary.charsIn, summary.charsOut)));
        for (Map.Entry<String, Integer> entry : summary.byModel.entrySet()) {
            totals.addView(line(entry.getValue() + " \u00b7 " + entry.getKey()));
        }
        LinearLayout.LayoutParams totalsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        totalsParams.bottomMargin = Ui.dp(this, 12);
        list.addView(totals, totalsParams);

        if (records.isEmpty()) {
            TextView none = Ui.label(this, getString(R.string.usage_empty));
            none.setTextSize(13f);
            list.addView(none);
            return;
        }

        SimpleDateFormat stamp = new SimpleDateFormat("d MMM, HH:mm", Locale.getDefault());
        for (int i = 0; i < Math.min(20, records.size()); i++) {
            Usage.Record record = records.get(i);
            LinearLayout card = Ui.card(this);
            card.addView(Ui.title(this, record.model == null || record.model.isEmpty()
                    ? record.engine : record.model, 14f));
            card.addView(line(stamp.format(new Date(record.at)) + "  \u00b7  "
                    + (record.ms / 1000d) + "s  \u00b7  "
                    + record.charsIn + " \u2192 " + record.charsOut + " chars"
                    + (record.ok ? "" : "  \u00b7  " + getString(R.string.usage_failed))));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.bottomMargin = Ui.dp(this, 6);
            list.addView(card, params);
        }

        TextView note = Ui.label(this, getString(R.string.usage_note));
        note.setTextSize(12f);
        LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        noteParams.topMargin = Ui.dp(this, 10);
        list.addView(note, noteParams);
    }

    private TextView line(String text) {
        TextView view = Ui.label(this, text);
        view.setTextSize(13f);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 4);
        view.setLayoutParams(params);
        return view;
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.usage_clear_ask)
                .setPositiveButton(R.string.clear, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        usage.clear();
                        render();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
