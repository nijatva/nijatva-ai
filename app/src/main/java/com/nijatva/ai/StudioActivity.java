package com.nijatva.ai;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.nijatva.signature.SignatureTheme;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * One prompt in, one image out, from the image endpoint the user configured.
 *
 * <p>Nothing is generated on the phone and no Nijatva server is involved: the request goes from this
 * device straight to the endpoint in Settings → Image generation.
 */
public class StudioActivity extends Activity {

    private static final int REQUEST_SAVE = 51;

    private EditText prompt;
    private TextView generate;
    private TextView status;
    private ImageView result;
    private LinearLayout resultBox;
    private final List<TextView> shapeChips = new ArrayList<>();
    private int shape;
    private Bitmap bitmap;
    private boolean busy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SignatureTheme.applyTo(this);
        setContentView(buildScreen());
        refreshStatus();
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
        bar.addView(Ui.title(this, getString(R.string.studio), 20f));
        root.addView(bar);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 24));

        prompt = new EditText(this);
        prompt.setHint(R.string.studio_prompt_hint);
        prompt.setHintTextColor(SignatureTheme.muted(this));
        prompt.setTextColor(SignatureTheme.onSurface(this));
        prompt.setTextSize(15f);
        prompt.setMinLines(3);
        prompt.setMaxLines(8);
        prompt.setGravity(Gravity.TOP | Gravity.START);
        prompt.setBackground(Ui.outlined(this, SignatureTheme.surface(this),
                SignatureTheme.hairline(this), 18));
        prompt.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        content.addView(prompt);

        LinearLayout shapes = new LinearLayout(this);
        shapes.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams shapeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shapeParams.topMargin = Ui.dp(this, 12);
        for (int i = 0; i < 3; i++) {
            final int index = i;
            TextView chip = Ui.pill(this, ImageClient.aspectLabel(i), i == shape);
            chip.setTextSize(12f);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    shape = index;
                    paintShapes();
                }
            });
            LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipParams.rightMargin = Ui.dp(this, 6);
            shapeChips.add(chip);
            shapes.addView(chip, chipParams);
        }
        content.addView(shapes, shapeParams);

        generate = Ui.primaryButton(this, getString(R.string.studio_generate));
        generate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                start();
            }
        });
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonParams.topMargin = Ui.dp(this, 14);
        content.addView(generate, buttonParams);

        status = Ui.label(this, "");
        status.setTextSize(12f);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = Ui.dp(this, 10);
        content.addView(status, statusParams);

        resultBox = new LinearLayout(this);
        resultBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        boxParams.topMargin = Ui.dp(this, 14);
        content.addView(resultBox, boxParams);

        scroll.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll);
        return root;
    }

    private void paintShapes() {
        for (int i = 0; i < shapeChips.size(); i++) {
            Ui.stylePill(this, shapeChips.get(i), i == shape);
            shapeChips.get(i).setText(ImageClient.aspectLabel(i));
        }
    }

    private void refreshStatus() {
        if (ImageSettings.isConfigured(this)) {
            status.setText(getString(R.string.studio_ready, ImageSettings.model(this),
                    ImageSettings.baseUrl(this)));
        } else {
            status.setText(R.string.studio_not_configured);
        }
    }

    private void start() {
        final String text = prompt.getText().toString().trim();
        if (text.isEmpty() || busy) {
            return;
        }
        if (!ImageSettings.isConfigured(this)) {
            toast(getString(R.string.studio_not_configured));
            return;
        }
        busy = true;
        generate.setEnabled(false);
        generate.setText(R.string.studio_working);
        status.setText(R.string.studio_working);
        final String size = ImageClient.sizeFor(shape);
        final long started = System.currentTimeMillis();

        new Thread(new Runnable() {
            @Override
            public void run() {
                Bitmap made = null;
                String failure = null;
                try {
                    made = ImageClient.generate(StudioActivity.this, text, size);
                } catch (Exception e) {
                    failure = e.getMessage() == null ? getString(R.string.studio_failed) : e.getMessage();
                }
                final Bitmap image = made;
                final String error = failure;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        generate.setEnabled(true);
                        generate.setText(R.string.studio_generate);
                        new Usage(StudioActivity.this).add(new Usage.Record(
                                System.currentTimeMillis(), "Studio", ImageSettings.model(StudioActivity.this),
                                System.currentTimeMillis() - started, text.length(), 0, image != null));
                        if (image == null) {
                            status.setText(error);
                            return;
                        }
                        show(image);
                    }
                });
            }
        }).start();
    }

    private void show(Bitmap image) {
        bitmap = image;
        resultBox.removeAllViews();
        result = new ImageView(this);
        result.setAdjustViewBounds(true);
        result.setScaleType(ImageView.ScaleType.FIT_CENTER);
        result.setContentDescription(getString(R.string.studio_result));
        result.setImageBitmap(image);
        resultBox.addView(result, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionParams.topMargin = Ui.dp(this, 10);

        TextView save = action(getString(R.string.studio_save));
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveImage();
            }
        });
        actions.addView(save);

        TextView copy = action(getString(R.string.copy_prompt));
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name),
                            prompt.getText().toString()));
                    toast(getString(R.string.copied));
                }
            }
        });
        actions.addView(copy);

        resultBox.addView(actions, actionParams);
        status.setText(getString(R.string.studio_done));
    }

    private TextView action(String label) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextSize(13f);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setTextColor(SignatureTheme.accent(this));
        view.setPadding(0, Ui.dp(this, 6), Ui.dp(this, 18), Ui.dp(this, 6));
        return view;
    }

    private void saveImage() {
        if (bitmap == null) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/png");
        intent.putExtra(Intent.EXTRA_TITLE, "nijatva-" + System.currentTimeMillis() + ".png");
        try {
            startActivityForResult(intent, REQUEST_SAVE);
        } catch (Exception e) {
            toast(getString(R.string.studio_failed));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_SAVE || resultCode != RESULT_OK || data == null) {
            return;
        }
        Uri uri = data.getData();
        if (uri == null || bitmap == null) {
            return;
        }
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                return;
            }
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.flush();
            toast(getString(R.string.studio_saved));
        } catch (Exception e) {
            toast(getString(R.string.studio_failed));
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
