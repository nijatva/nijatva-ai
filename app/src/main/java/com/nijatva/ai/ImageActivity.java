package com.nijatva.ai;

import android.app.Activity;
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

/** Endpoint, model and key for image generation — separate from the chat provider on purpose. */
public class ImageActivity extends Activity {

    private EditText baseUrlField;
    private EditText modelField;
    private EditText keyField;
    private TextView status;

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
        bar.addView(Ui.title(this, getString(R.string.image_title), 20f));
        root.addView(bar);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 24));

        TextView intro = Ui.label(this, getString(R.string.image_intro));
        content.addView(intro);

        baseUrlField = field(getString(R.string.field_base_url), getString(R.string.image_url_hint),
                InputType.TYPE_TEXT_VARIATION_URI);
        content.addView(baseUrlField, spaced());

        modelField = field(getString(R.string.field_model), getString(R.string.image_model_hint),
                InputType.TYPE_CLASS_TEXT);
        content.addView(modelField, spaced());

        keyField = field(getString(R.string.field_key), getString(R.string.field_key_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        content.addView(keyField, spaced());

        TextView save = Ui.primaryButton(this, getString(R.string.save));
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ImageSettings.setBaseUrl(ImageActivity.this, baseUrlField.getText().toString());
                ImageSettings.setModel(ImageActivity.this, modelField.getText().toString());
                ImageSettings.setKey(ImageActivity.this, keyField.getText().toString());
                load();
                Toast.makeText(ImageActivity.this, R.string.saved, Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        saveParams.topMargin = Ui.dp(this, 16);
        content.addView(save, saveParams);

        status = Ui.label(this, "");
        status.setTextSize(12f);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = Ui.dp(this, 12);
        content.addView(status, statusParams);

        TextView note = Ui.label(this, getString(R.string.image_note));
        note.setTextSize(12f);
        LinearLayout.LayoutParams noteParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        noteParams.topMargin = Ui.dp(this, 12);
        content.addView(note, noteParams);

        scroll.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll);
        return root;
    }

    private EditText field(String hint, String placeholder, int inputType) {
        EditText view = new EditText(this);
        view.setHint(placeholder);
        view.setHintTextColor(SignatureTheme.muted(this));
        view.setTextColor(SignatureTheme.onSurface(this));
        view.setTextSize(15f);
        view.setInputType(inputType);
        view.setSingleLine(true);
        view.setContentDescription(hint);
        view.setBackground(Ui.outlined(this, SignatureTheme.surface(this),
                SignatureTheme.hairline(this), 16));
        view.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        return view;
    }

    private LinearLayout.LayoutParams spaced() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 10);
        return params;
    }

    private void load() {
        baseUrlField.setText(ImageSettings.baseUrl(this));
        modelField.setText(ImageSettings.model(this));
        String key = ImageSettings.key(this);
        keyField.setText(key == null ? "" : key);
        status.setText(ImageSettings.isConfigured(this)
                ? getString(R.string.image_ready) : getString(R.string.image_not_ready));
    }
}
