package com.nijatva.ai;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.nijatva.signature.SignatureTheme;

import java.util.ArrayList;
import java.util.List;

/** Three ways to answer, and the two screens that configure the interesting ones. */
public class EngineActivity extends Activity {

    private final List<TextView> options = new ArrayList<>();
    private LinearLayout detail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SignatureTheme.applyTo(this);
        setContentView(buildScreen());
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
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
        header.addView(Ui.title(this, getString(R.string.engine_title), 21f));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 20), Ui.dp(this, 6), Ui.dp(this, 20), Ui.dp(this, 28));
        scroll.addView(content, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        options.clear();
        options.add(option(content, EnginePrefs.RULES, getString(R.string.engine_rules),
                getString(R.string.engine_rules_note)));
        options.add(option(content, EnginePrefs.ON_DEVICE, getString(R.string.engine_device),
                getString(R.string.engine_device_note)));
        options.add(option(content, EnginePrefs.CLOUD, getString(R.string.engine_cloud),
                getString(R.string.engine_cloud_note)));
        options.add(option(content, EnginePrefs.AUTO, getString(R.string.engine_auto),
                getString(R.string.engine_auto_note)));

        detail = new LinearLayout(this);
        detail.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams detailParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        detailParams.topMargin = Ui.dp(this, 8);
        content.addView(detail, detailParams);

        TextView footnote = Ui.label(this, getString(R.string.engine_footnote));
        footnote.setTextSize(13f);
        footnote.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams noteParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        noteParams.topMargin = Ui.dp(this, 18);
        content.addView(footnote, noteParams);

        root.addView(scroll);
        return root;
    }

    private TextView option(LinearLayout parent, final int engine, String title, String note) {
        LinearLayout card = Ui.card(this);
        LinearLayout.LayoutParams params = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 10);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleView = Ui.title(this, title, 16f);
        head.addView(titleView);

        View spacer = new View(this);
        head.addView(spacer, Ui.lp(0, 1, 1f));

        TextView state = Ui.label(this, "");
        state.setId(View.generateViewId());
        head.addView(state);
        card.addView(head);

        TextView noteView = Ui.label(this, note);
        noteView.setTextSize(13f);
        noteView.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams noteParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        noteParams.topMargin = Ui.dp(this, 6);
        card.addView(noteView, noteParams);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EnginePrefs.setEngine(EngineActivity.this, engine);
                refresh();
            }
        });

        parent.addView(card, params);
        return titleView;
    }

    private void refresh() {
        int current = EnginePrefs.engine(this);
        int[] values = {EnginePrefs.RULES, EnginePrefs.ON_DEVICE, EnginePrefs.CLOUD, EnginePrefs.AUTO};
        for (int i = 0; i < options.size() && i < values.length; i++) {
            TextView view = options.get(i);
            boolean selected = values[i] == current;
            view.setTextColor(selected ? SignatureTheme.accent(this) : SignatureTheme.onSurface(this));
            view.setTypeface(Typeface.DEFAULT, selected ? Typeface.BOLD : Typeface.NORMAL);
        }
        detail.removeAllViews();
        if (current == EnginePrefs.ON_DEVICE) {
            addModelRow();
        } else if (current == EnginePrefs.CLOUD || current == EnginePrefs.AUTO) {
            addCloudRow();
        }
    }

    private void addModelRow() {
        ModelCatalog.Model model = ModelCatalog.byId(EnginePrefs.onDeviceModel(this));
        boolean ready = ModelStore.isReady(this, model);
        boolean runtime = OnDeviceRuntime.Registry.current() != null;

        detail.addView(row(getString(R.string.models_title),
                model.label + " · " + (ready ? getString(R.string.model_downloaded) : getString(R.string.model_not_downloaded)),
                new Intent(this, ModelsActivity.class)));

        TextView note = Ui.label(this, runtime ? getString(R.string.runtime_linked) : getString(R.string.runtime_missing));
        note.setTextSize(13f);
        note.setLineSpacing(Ui.dp(this, 3), 1f);
        detail.addView(note);
    }

    private void addCloudRow() {
        String keyState = EnginePrefs.hasApiKey(this)
                ? getString(R.string.key_saved)
                : getString(R.string.key_missing);
        detail.addView(row(getString(R.string.cloud_title),
                EnginePrefs.cloudModel(this) + " · " + keyState,
                new Intent(this, ApiKeyActivity.class)));
    }

    private View row(String title, String subtitle, final Intent target) {
        LinearLayout card = Ui.card(this);
        LinearLayout.LayoutParams params = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 10);

        card.addView(Ui.title(this, title, 16f));
        TextView subtitleView = Ui.label(this, subtitle);
        subtitleView.setTextSize(13f);
        LinearLayout.LayoutParams subtitleParams = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = Ui.dp(this, 4);
        card.addView(subtitleView, subtitleParams);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(target);
            }
        });
        card.setLayoutParams(params);
        return card;
    }
}
