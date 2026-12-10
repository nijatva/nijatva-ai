package com.nijatva.ai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.content.ContentValues;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.nijatva.signature.SignatureTheme;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The whole product on one screen: a drawer for what you did before, a conversation, and a
 * composer at the bottom. Nothing is hidden behind a wizard.
 */
public class ChatActivity extends Activity {

    private static final int REQUEST_SPEECH = 41;
    private static final int REQUEST_FILE = 42;
    private static final int REQUEST_CAMERA = 43;
    private static final int REQUEST_PHOTO = 44;
    private static final int REQUEST_EXPORT = 45;

    /** Used by the Library to reopen one saved run. */
    public static final String EXTRA_ENTRY = "entry_id";

    private final List<Store.Thread> recents = new ArrayList<>();
    private final StringBuilder buffer = new StringBuilder();

    private Store store;
    private Assistant assistant;
    private Mode mode = Mode.CHAT;

    private LinearLayout messageList;
    private LinearLayout emptyState;
    private ScrollView scroll;
    private EditText input;
    private TextView sendButton;
    private TextView modePill;
    private TextView enginePill;
    private LinearLayout drawer;
    private View scrim;
    private boolean drawerOpen;
    private boolean busy;
    private TextView streamingBubble;
    private int renderedLength;
    private LinearLayout streamingCard;
    private TextToSpeech tts;
    private boolean ttsReady;
    private String pendingImage;
    /** Set when the photo was picked for its text, not as an attachment. */
    private boolean readTextFromPhoto;
    private String threadId = newThreadId();
    private String pendingExport;
    private EditText threadSearch;
    private String lastText = "";
    private String lastAutoReason;
    private boolean thinkHarder;
    /** Every run gets a number; late callbacks from an old run are ignored. */
    private int runToken;
    private long runStartedAt;
    private Assistant running;
    private Mode lastMode = Mode.SUMMARISE;
    private Uri pendingCameraUri;
    private TextView attachChip;

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("thread_id", threadId);
        outState.putString("mode", mode.key);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SignatureTheme.applyTo(this);
        store = new Store(this);
        assistant = EngineRouter.forCurrentEngine(this);
        setContentView(buildScreen());
        refreshEngine();
        showEmptyState();
        if (savedInstanceState != null && savedInstanceState.getString("thread_id") != null) {
            openThread(savedInstanceState.getString("thread_id"));
            setMode(Mode.fromKey(savedInstanceState.getString("mode")));
        }
        readIntent(getIntent());
        openRequestedEntry(getIntent());
        restoreDraft();
        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                ttsReady = status == TextToSpeech.SUCCESS;
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        readIntent(intent);
    }

    /** Text handed over by the share sheet or the selection menu lands in the composer. */
    private void readIntent(Intent intent) {
        if (intent == null || input == null) {
            return;
        }
        String action = intent.getAction();
        if (!Intent.ACTION_PROCESS_TEXT.equals(action) && !Intent.ACTION_SEND.equals(action)) {
            return;
        }
        CharSequence text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
        if (text == null) {
            text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        }
        if (text == null || text.length() == 0) {
            return;
        }
        input.setText(text);
        input.setSelection(input.getText().length());
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (input != null && !busy) {
            EnginePrefs.setDraft(this, input.getText().toString(), mode.key);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        assistant = EngineRouter.forCurrentEngine(this);
        refreshEngine();
        loadRecents();
    }

    // ------------------------------------------------------------------- layout

    private View buildScreen() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(SignatureTheme.background(this));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setFitsSystemWindows(true);
        content.addView(topBar());

        scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        scroll.setFillViewport(true);
        messageList = new LinearLayout(this);
        messageList.setOrientation(LinearLayout.VERTICAL);
        messageList.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 16));
        scroll.addView(messageList, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(scroll);

        content.addView(composer());
        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        scrim = new View(this);
        scrim.setBackgroundColor(0xB3000000);
        scrim.setVisibility(View.GONE);
        scrim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeDrawer();
            }
        });
        root.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        drawer = buildDrawer();
        FrameLayout.LayoutParams drawerParams = new FrameLayout.LayoutParams(
                Ui.dp(this, 300), ViewGroup.LayoutParams.MATCH_PARENT);
        drawerParams.gravity = Gravity.START;
        drawer.setTranslationX(-Ui.dp(this, 300));
        root.addView(drawer, drawerParams);
        return root;
    }

    private View topBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 6));

        ImageView menu = new ImageView(this);
        menu.setImageResource(R.drawable.ic_menu);
        menu.setContentDescription(getString(R.string.menu));
        menu.setColorFilter(SignatureTheme.onSurface(this));
        menu.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        menu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDrawer();
            }
        });
        bar.addView(menu, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));

        View spacer = new View(this);
        bar.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        enginePill = Ui.pill(this, "", false);
        enginePill.setTextSize(12f);
        enginePill.setMaxWidth(Ui.dp(this, 200));
        enginePill.setSingleLine(true);
        enginePill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ChatActivity.this, EngineActivity.class));
            }
        });
        bar.addView(enginePill);
        return bar;
    }

    private View composer() {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(Ui.outlined(this, SignatureTheme.surface(this),
                SignatureTheme.hairline(this), 26));
        shell.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 8));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 12));
        shell.setLayoutParams(params);

        attachChip = new TextView(this);
        attachChip.setTextSize(12f);
        attachChip.setTextColor(SignatureTheme.accent(this));
        attachChip.setPadding(0, 0, 0, Ui.dp(this, 4));
        attachChip.setVisibility(View.GONE);
        attachChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clearPendingImage();
            }
        });
        shell.addView(attachChip);

        input = new EditText(this);
        input.setHint(R.string.ask_anything);
        input.setHintTextColor(SignatureTheme.muted(this));
        input.setTextColor(SignatureTheme.onSurface(this));
        input.setTextSize(16f);
        input.setBackgroundColor(0x00000000);
        input.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        input.setMaxLines(5);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        shell.addView(input);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = Ui.dp(this, 4);

        TextView plus = circle("+", 0x00000000, SignatureTheme.muted(this), 36, true);
        plus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showComposerMenu();
            }
        });
        row.addView(plus);

        modePill = Ui.pill(this, getString(labelFor(mode)), true);
        LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillParams.leftMargin = Ui.dp(this, 8);
        modePill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showModeMenu();
            }
        });
        row.addView(modePill, pillParams);

        View spacer = new View(this);
        row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        ImageView mic = new ImageView(this);
        mic.setImageResource(R.drawable.ic_mic);
        mic.setContentDescription(getString(R.string.voice_prompt));
        mic.setColorFilter(SignatureTheme.muted(this));
        mic.setPadding(Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9), Ui.dp(this, 9));
        mic.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speak();
            }
        });
        row.addView(mic, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));

        sendButton = circle("\u2191", SignatureTheme.accent(this),
                SignatureTheme.onAccent(SignatureTheme.accent(this)), 40, false);
        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(
                Ui.dp(this, 40), Ui.dp(this, 40));
        sendParams.leftMargin = Ui.dp(this, 6);
        sendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (busy) {
                    stop();
                } else {
                    send();
                }
            }
        });
        sendButton.setContentDescription(getString(R.string.run));
        row.addView(sendButton, sendParams);

        shell.addView(row, rowParams);
        return shell;
    }

    private LinearLayout buildDrawer() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(SignatureTheme.background(this));
        panel.setPadding(Ui.dp(this, 16), Ui.dp(this, 24), Ui.dp(this, 12), Ui.dp(this, 12));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.title(this, getString(R.string.app_name), 22f),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView searchIcon = new ImageView(this);
        searchIcon.setImageResource(R.drawable.ic_search);
        searchIcon.setContentDescription(getString(R.string.search_chats));
        searchIcon.setColorFilter(SignatureTheme.onSurface(this));
        searchIcon.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        searchIcon.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (threadSearch == null) {
                    return;
                }
                threadSearch.setVisibility(threadSearch.getVisibility() == View.VISIBLE
                        ? View.GONE : View.VISIBLE);
                if (threadSearch.getVisibility() == View.VISIBLE) {
                    threadSearch.requestFocus();
                }
            }
        });
        head.addView(searchIcon, new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42)));
        panel.addView(head);

        panel.addView(drawerIconRow(R.drawable.ic_newchat, getString(R.string.new_chat),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        closeDrawer();
                        newChat();
                    }
                }));
        panel.addView(drawerIconRow(R.drawable.ic_library, getString(R.string.library_title),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        closeDrawer();
                        startActivity(new Intent(ChatActivity.this, LibraryActivity.class));
                    }
                }));
        panel.addView(drawerIconRow(R.drawable.ic_image, getString(R.string.studio),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        closeDrawer();
                        startActivity(new Intent(ChatActivity.this, StudioActivity.class));
                    }
                }));
        panel.addView(drawerIconRow(R.drawable.ic_folder, getString(R.string.tab_projects),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        closeDrawer();
                        Intent intent = new Intent(ChatActivity.this, LibraryActivity.class);
                        intent.putExtra("tab", 2);
                        startActivity(intent);
                    }
                }));
        panel.addView(drawerIconRow(R.drawable.ic_image, getString(R.string.sheet_photos),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        closeDrawer();
                        pickPhoto();
                    }
                }));
        panel.addView(drawerIconRow(R.drawable.ic_clock, getString(R.string.scheduled),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        explain(R.string.scheduled, R.string.scheduled_note);
                    }
                }));
        panel.addView(drawerIconRow(R.drawable.ic_plug, getString(R.string.plugins),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        explain(R.string.plugins, R.string.plugins_note);
                    }
                }));

        TextView recentsLabel = Ui.label(this, getString(R.string.recent_chats));
        recentsLabel.setTextSize(13f);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = Ui.dp(this, 16);
        labelParams.bottomMargin = Ui.dp(this, 4);
        panel.addView(recentsLabel, labelParams);

        threadSearch = new EditText(this);
        threadSearch.setHint(R.string.search_chats);
        threadSearch.setHintTextColor(SignatureTheme.muted(this));
        threadSearch.setTextColor(SignatureTheme.onSurface(this));
        threadSearch.setTextSize(13f);
        threadSearch.setSingleLine(true);
        threadSearch.setVisibility(View.GONE);
        threadSearch.setBackground(Ui.outlined(this, SignatureTheme.surface(this),
                SignatureTheme.hairline(this), 18));
        threadSearch.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        threadSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                loadRecents();
            }
        });
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchParams.bottomMargin = Ui.dp(this, 6);
        panel.addView(threadSearch, searchParams);

        ScrollView recentScroll = new ScrollView(this);
        recentScroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout recentHolder = new LinearLayout(this);
        recentHolder.setOrientation(LinearLayout.VERTICAL);
        recentHolder.setId(R.id.recent_holder);
        recentScroll.addView(recentHolder, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(recentScroll);

        TextView seeAll = Ui.label(this, getString(R.string.see_all));
        seeAll.setTextSize(13f);
        seeAll.setTextColor(SignatureTheme.muted(this));
        seeAll.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), 0, Ui.dp(this, 8));
        seeAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeDrawer();
                startActivity(new Intent(ChatActivity.this, LibraryActivity.class));
            }
        });
        panel.addView(seeAll);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams bottomParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bottomParams.topMargin = Ui.dp(this, 8);

        TextView chatPill = Ui.primaryButton(this, "\u270E  " + getString(R.string.chat_short));
        chatPill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeDrawer();
                newChat();
            }
        });
        bottom.addView(chatPill, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView avatar = new TextView(this);
        avatar.setText("VD");
        avatar.setTextSize(13f);
        avatar.setGravity(Gravity.CENTER);
        avatar.setTextColor(SignatureTheme.accent(this));
        GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(SignatureTheme.soft(SignatureTheme.accent(this), 0x33));
        avatar.setBackground(disc);
        avatar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeDrawer();
                startActivity(new Intent(ChatActivity.this, SettingsActivity.class));
            }
        });
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(
                Ui.dp(this, 40), Ui.dp(this, 40));
        avatarParams.leftMargin = Ui.dp(this, 10);
        bottom.addView(avatar, avatarParams);
        panel.addView(bottom, bottomParams);

        return panel;
    }

    private View drawerIconRow(int iconRes, String label, View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12));
        row.setOnClickListener(listener);

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setContentDescription(label);
        icon.setColorFilter(SignatureTheme.onSurface(this));
        row.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));

        TextView text = new TextView(this);
        text.setText(label);
        text.setTextSize(16f);
        text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        text.setTextColor(SignatureTheme.onSurface(this));
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        textParams.leftMargin = Ui.dp(this, 14);
        row.addView(text, textParams);
        return row;
    }

    /** A row that is honest about not being built yet, instead of doing nothing when tapped. */
    private void explain(int titleRes, int bodyRes) {
        new AlertDialog.Builder(this)
                .setTitle(titleRes)
                .setMessage(bodyRes)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private TextView drawerRow(String text, View.OnClickListener listener) {
        TextView row = new TextView(this);
        row.setText(text);
        row.setTextSize(15f);
        row.setTextColor(SignatureTheme.onSurface(this));
        row.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12));
        row.setOnClickListener(listener);
        return row;
    }

    // -------------------------------------------------------------------- state

    private void openDrawer() {
        drawerOpen = true;
        scrim.setVisibility(View.VISIBLE);
        scrim.setAlpha(0f);
        scrim.animate().alpha(1f).setDuration(180).start();
        drawer.animate().translationX(0f).setDuration(220).start();
    }

    private void closeDrawer() {
        if (!drawerOpen) {
            return;
        }
        drawerOpen = false;
        scrim.animate().alpha(0f).setDuration(180).withEndAction(new Runnable() {
            @Override
            public void run() {
                scrim.setVisibility(View.GONE);
            }
        }).start();
        drawer.animate().translationX(-Ui.dp(this, 300)).setDuration(220).start();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (drawerOpen) {
            closeDrawer();
            return;
        }
        super.onBackPressed();
    }

    private void refreshEngine() {
        if (enginePill == null) {
            return;
        }
        String engine = EngineRouter.shortLabel(this);
        if (EnginePrefs.engine(this) == EnginePrefs.CLOUD) {
            engine = engine + " · " + EnginePrefs.cloudModel(this);
        } else if (EnginePrefs.engine(this) == EnginePrefs.ON_DEVICE) {
            engine = engine + " · " + ModelCatalog.byId(EnginePrefs.onDeviceModel(this)).label;
        }
        enginePill.setText(TextUtil.trimTo(engine, 24));
        enginePill.setTextColor(SignatureTheme.accent(this));
    }

    private void loadRecents() {
        recents.clear();
        String query = threadSearch == null ? "" : threadSearch.getText().toString();
        recents.addAll(store.searchThreads(query));
        LinearLayout holder = findViewById(R.id.recent_holder);
        if (holder == null) {
            return;
        }
        holder.removeAllViews();
        if (recents.isEmpty()) {
            TextView none = Ui.label(this, getString(R.string.no_recent));
            none.setTextSize(13f);
            holder.addView(none);
            return;
        }
        for (int i = 0; i < Math.min(10, recents.size()); i++) {
            final Store.Thread thread = recents.get(i);
            TextView row = drawerRow((thread.pinned ? "\u2605 " : "") + thread.title,
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            closeDrawer();
                            openThread(thread.id);
                        }
                    });
            row.setTextSize(14f);
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    threadMenu(thread);
                    return true;
                }
            });
            holder.addView(row);
        }
    }

    private void threadMenu(final Store.Thread thread) {
        String[] items = {
                getString(R.string.rename),
                getString(thread.pinned ? R.string.unpin : R.string.pin),
                getString(R.string.export),
                getString(R.string.delete)
        };
        new AlertDialog.Builder(this)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            renameThread(thread);
                        } else if (which == 1) {
                            store.setPinned(thread.id, !thread.pinned);
                            loadRecents();
                        } else if (which == 2) {
                            exportThread(thread);
                        } else {
                            store.deleteThread(thread.id);
                            if (thread.id.equals(threadId)) {
                                newChat();
                            }
                            loadRecents();
                            toast(getString(R.string.deleted));
                        }
                    }
                })
                .show();
    }

    /** A conversation as one Markdown file, through SAF — no storage permission, no copy kept. */
    private void exportThread(Store.Thread thread) {
        List<Store.Entry> entries = store.thread(thread.id);
        if (entries.isEmpty()) {
            toast(getString(R.string.nothing_to_export));
            return;
        }
        StringBuilder markdown = new StringBuilder();
        markdown.append("# ").append(thread.title).append("\n\n");
        java.text.SimpleDateFormat stamp = new java.text.SimpleDateFormat("d MMM yyyy, HH:mm",
                java.util.Locale.getDefault());
        for (Store.Entry entry : entries) {
            markdown.append("**").append(modeName(entry.mode)).append("** · ")
                    .append(stamp.format(new java.util.Date(entry.at))).append("\n\n");
            if (entry.input != null && !entry.input.trim().isEmpty()) {
                markdown.append("> ").append(entry.input.trim().replace("\n", "\n> ")).append("\n\n");
            }
            markdown.append(entry.output.trim()).append("\n\n---\n\n");
        }
        pendingExport = markdown.toString();

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/markdown");
        intent.putExtra(Intent.EXTRA_TITLE, thread.title.replaceAll("[^\\p{L}\\p{N} _-]", "") + ".md");
        try {
            startActivityForResult(intent, REQUEST_EXPORT);
        } catch (Exception e) {
            toast(getString(R.string.nothing_to_export));
        }
    }

    private String modeName(String key) {
        return getString(Mode.fromKey(key) == Mode.CHAT ? R.string.mode_chat
                : labelFor(Mode.fromKey(key)));
    }

    private void writeExport(Uri uri) {
        if (pendingExport == null || uri == null) {
            return;
        }
        try (java.io.OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                return;
            }
            out.write(pendingExport.getBytes(java.nio.charset.Charset.forName("UTF-8")));
            out.flush();
            toast(getString(R.string.exported));
        } catch (Exception e) {
            toast(getString(R.string.nothing_to_export));
        } finally {
            pendingExport = null;
        }
    }

    private void renameThread(final Store.Thread thread) {
        final EditText field = new EditText(this);
        field.setText(thread.title);
        field.setTextColor(SignatureTheme.onSurface(this));
        new AlertDialog.Builder(this)
                .setTitle(R.string.rename)
                .setView(field)
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.renameThread(thread.id, field.getText().toString());
                        loadRecents();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void openThread(String id) {
        threadId = id;
        clearMessages();
        List<Store.Entry> entries = store.thread(id);
        if (entries.isEmpty()) {
            showEmptyState();
            return;
        }
        for (Store.Entry entry : entries) {
            if (entry.input != null && !entry.input.trim().isEmpty()) {
                addUserTurn(entry.input);
            }
            LinearLayout card = addAssistantTurn(entry.output);
            addActions(card, entry.output, entry.id, entry.input, Mode.fromKey(entry.mode));
        }
    }

    private static String newThreadId() {
        return "t" + System.currentTimeMillis();
    }

    private void newChat() {
        threadId = newThreadId();
        messageList.removeAllViews();
        showEmptyState();
        input.setText("");
        EnginePrefs.setDraft(this, "", mode.key);
    }

    private void showEmptyState() {
        emptyState = new LinearLayout(this);
        emptyState.setOrientation(LinearLayout.VERTICAL);
        emptyState.setGravity(Gravity.CENTER_HORIZONTAL);
        emptyState.setPadding(0, Ui.dp(this, 48), 0, 0);

        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.ic_launcher_foreground);
        mark.setContentDescription(getString(R.string.app_name));
        mark.setAlpha(0.22f);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(Ui.dp(this, 84), Ui.dp(this, 84));
        markParams.bottomMargin = Ui.dp(this, 14);
        emptyState.addView(mark, markParams);

        TextView title = Ui.title(this, getString(R.string.app_name), 22f);
        title.setGravity(Gravity.CENTER);
        emptyState.addView(title);

        TextView subtitle = Ui.label(this, getString(R.string.home_subtitle));
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setTextSize(14f);
        subtitle.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subParams.topMargin = Ui.dp(this, 8);
        subParams.leftMargin = Ui.dp(this, 20);
        subParams.rightMargin = Ui.dp(this, 20);
        emptyState.addView(subtitle, subParams);

        TextView tryLabel = Ui.label(this, getString(R.string.suggestions));
        tryLabel.setTextSize(12f);
        LinearLayout.LayoutParams tryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tryParams.topMargin = Ui.dp(this, 22);
        emptyState.addView(tryLabel, tryParams);

        LinearLayout suggestions = new LinearLayout(this);
        suggestions.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams suggestionsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        suggestionsParams.topMargin = Ui.dp(this, 8);

        Mode[] all = Mode.values();
        for (int i = 0; i < all.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            row.addView(suggestion(all[i]));
            if (i + 1 < all.length) {
                LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                gap.leftMargin = Ui.dp(this, 8);
                row.addView(suggestion(all[i + 1]), gap);
            }
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowParams.topMargin = Ui.dp(this, 8);
            suggestions.addView(row, rowParams);
        }
        emptyState.addView(suggestions, suggestionsParams);

        messageList.addView(emptyState);
    }

    private View suggestion(final Mode value) {
        TextView chip = Ui.pill(this, getString(labelFor(value)), false);
        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMode(value);
                input.requestFocus();
            }
        });
        return chip;
    }

    private void clearMessages() {
        messageList.removeAllViews();
        emptyState = null;
    }

    // -------------------------------------------------------------------- turns

    private void addUserTurn(String text) {
        if (emptyState != null) {
            clearMessages();
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowParams.topMargin = Ui.dp(this, 14);

        TextView bubble = new TextView(this);
        bubble.setText(text);
        bubble.setTextSize(15f);
        bubble.setTextColor(SignatureTheme.onSurface(this));
        bubble.setLineSpacing(Ui.dp(this, 3), 1f);
        bubble.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        bubble.setBackground(Ui.fill(this, SignatureTheme.surface(this), 18));
        LinearLayout.LayoutParams bubbleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bubbleParams.leftMargin = Ui.dp(this, 48);
        row.addView(bubble, bubbleParams);

        bubble.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                editAndResend(text);
                return true;
            }
        });

        messageList.addView(row, rowParams);
        scrollDown();
    }

    /** Change the question and ask it again, as a new turn in the same conversation. */
    private void editAndResend(final String original) {
        final EditText field = new EditText(this);
        field.setText(original);
        field.setTextColor(SignatureTheme.onSurface(this));
        field.setMinLines(3);
        field.setMaxLines(8);
        field.setGravity(Gravity.TOP | Gravity.START);
        field.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));

        new AlertDialog.Builder(this)
                .setTitle(R.string.edit_question)
                .setView(field)
                .setPositiveButton(R.string.resend, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String edited = field.getText().toString().trim();
                        if (edited.isEmpty() || busy) {
                            return;
                        }
                        addUserTurn(edited);
                        addAssistantTurn(getString(R.string.thinking));
                        startRun(edited, mode);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private LinearLayout addAssistantTurn(String text) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = Ui.dp(this, 12);
        cardParams.rightMargin = Ui.dp(this, 24);

        TextView bubble = new TextView(this);
        bubble.setTextSize(15f);
        bubble.setTextColor(SignatureTheme.onSurface(this));
        bubble.setLineSpacing(Ui.dp(this, 5), 1f);
        bubble.setTextIsSelectable(true);
        renderInto(bubble, text);
        card.addView(bubble);

        messageList.addView(card, cardParams);
        streamingBubble = bubble;
        streamingCard = card;
        scrollDown();
        return card;
    }

    private void addActions(final LinearLayout card, final String result, final String entryId) {
        addActions(card, result, entryId, null, null);
    }

    private void addActions(final LinearLayout card, final String result, final String entryId,
                            final String question, final Mode askedAs) {
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, 0, Ui.dp(this, 20), 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = Ui.dp(this, 8);

        actions.addView(action(getString(R.string.copy), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), result));
                    toast(getString(R.string.copied));
                }
            }
        }));
        actions.addView(action(getString(R.string.share), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, result);
                startActivity(Intent.createChooser(send, getString(R.string.share)));
            }
        }));
        actions.addView(action(getString(R.string.save_notes), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name));
                send.putExtra(Intent.EXTRA_TEXT, result);
                startActivity(Intent.createChooser(send, getString(R.string.save_notes)));
            }
        }));
        if (mode != Mode.SHORTEN) {
            actions.addView(action(getString(R.string.shorter), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    shortenAgain(result);
                }
            }));
        }
        actions.addView(action(getString(R.string.read_aloud), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                speak(result);
            }
        }));
        if (question != null) {
            actions.addView(action(getString(R.string.regenerate), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    addAssistantTurn(getString(R.string.thinking));
                    startRun(question, askedAs == null ? mode : askedAs);
                }
            }));
        }
        if (entryId != null) {
            actions.addView(action(getString(R.string.star), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.setStarred(entryId, true);
                    toast(getString(R.string.starred));
                }
            }));
            actions.addView(action(getString(R.string.move_to_project), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    chooseProject(entryId);
                }
            }));
        }
        android.widget.HorizontalScrollView strip = new android.widget.HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        strip.addView(actions);
        card.addView(strip, params);
    }

    private TextView action(String text, View.OnClickListener listener) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(12f);
        view.setTextColor(SignatureTheme.muted(this));
        view.setPadding(Ui.dp(this, 0), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 6));
        view.setOnClickListener(listener);
        return view;
    }

    // ------------------------------------------------------------------ running

    private void send() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            return;
        }
        if (pendingImage != null && !(EngineRouter.forCurrentEngine(this) instanceof CloudAssistant)) {
            toast(getString(R.string.image_needs_cloud));
            return;
        }
        input.setText("");
        EnginePrefs.setDraft(this, "", mode.key);
        addUserTurn(text);
        addAssistantTurn(getString(R.string.thinking));
        startRun(text, mode);
    }

    /** The conversation so far, oldest first, so a follow-up question has something to refer to. */
    private List<Assistant.Turn> history() {
        List<Assistant.Turn> turns = new ArrayList<>();
        for (Store.Entry entry : store.thread(threadId)) {
            if (entry.input != null && !entry.input.trim().isEmpty()) {
                turns.add(new Assistant.Turn(true, entry.input));
            }
            if (entry.output != null && !entry.output.trim().isEmpty()) {
                turns.add(new Assistant.Turn(false, entry.output));
            }
        }
        while (turns.size() > 12) {
            turns.remove(0);
        }
        return turns;
    }

    private void startRun(final String text, final Mode used) {
        final int token = ++runToken;
        runStartedAt = System.currentTimeMillis();
        final String threadAtStart = threadId;
        busy = true;
        lastText = text;
        lastMode = used;
        setBusy(true);
        buffer.setLength(0);
        renderedLength = 0;
        lastAutoReason = null;
        if (EnginePrefs.engine(this) == EnginePrefs.AUTO) {
            AutoPilot.Choice choice = AutoPilot.choose(this, text, pendingImage != null);
            if (choice != null) {
                assistant = new CloudAssistant(this, choice.profile, choice.model);
                lastAutoReason = choice.reason;
            } else {
                assistant = EngineRouter.forCurrentEngine(this);
            }
        } else {
            assistant = EngineRouter.forCurrentEngine(this);
        }
        final Assistant engine = assistant;
        running = engine;
        final String image = pendingImage;
        if (thinkHarder && engine instanceof CloudAssistant) {
            ((CloudAssistant) engine).setFast(false);
        }
        clearPendingImage();
        new Thread(new Runnable() {
            @Override
            public void run() {
                Assistant.Listener listener = new Assistant.Listener() {
                    @Override
                    public void onStart() {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (token != runToken) {
                                    return;
                                }
                                if (streamingBubble != null) {
                                    streamingBubble.setText("");
                                }
                            }
                        });
                    }

                    @Override
                    public void onDelta(final String chunk) {
                        if (token != runToken) {
                            return;
                        }
                        buffer.append(chunk);
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (token != runToken) {
                                    return;
                                }
                                if (streamingBubble != null
                                        && buffer.length() - renderedLength >= 24) {
                                    renderedLength = buffer.length();
                                    renderInto(streamingBubble, buffer.toString());
                                }
                                scrollDown();
                            }
                        });
                    }

                    @Override
                    public void onDone(final String full) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                finishRun(full, text, used);
                            }
                        });
                    }

                    @Override
                    public void onError(final String message) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                if (token != runToken) {
                                    return;
                                }
                                failRun(message);
                            }
                        });
                    }
                };

                List<Assistant.Turn> history = history();
                if (image != null && engine instanceof CloudAssistant) {
                    ((CloudAssistant) engine).runWithImageStreaming(used, text, image, history, listener);
                } else {
                    engine.runStreaming(used, text, history, listener);
                }
            }
        }).start();
    }

    private void record(String model, String source, String out, boolean ok) {
        long started = runStartedAt;
        new Usage(this).add(new Usage.Record(System.currentTimeMillis(),
                EngineRouter.shortLabel(this), model,
                started == 0 ? 0 : System.currentTimeMillis() - started,
                source == null ? 0 : source.length(), out == null ? 0 : out.length(), ok));
    }

    private void finishRun(String full, String source, Mode used) {
        setBusy(false);
        String out = full == null ? "" : full.trim();
        if (out.isEmpty()) {
            out = buffer.toString().trim();
        }
        if (out.isEmpty()) {
            failRun(getString(R.string.no_result));
            return;
        }
        if (streamingBubble != null) {
            renderInto(streamingBubble, out);
        }
        if (streamingCard != null && lastAutoReason != null) {
            TextView why = Ui.label(this, "Auto: " + lastAutoReason);
            why.setTextSize(11f);
            why.setTextColor(SignatureTheme.accent(this));
            LinearLayout.LayoutParams whyParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            whyParams.topMargin = Ui.dp(this, 6);
            streamingCard.addView(why, whyParams);
        }
        if (streamingCard != null) {
            TextView when = Ui.label(this, new SimpleDateFormat("HH:mm", Locale.getDefault())
                    .format(new Date()));
            when.setTextSize(11f);
            LinearLayout.LayoutParams whenParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            whenParams.topMargin = Ui.dp(this, 6);
            streamingCard.addView(when, whenParams);
        }
        store.add(used, source, out, threadId);
        List<Store.Entry> saved = store.list();
        String id = saved.isEmpty() ? null : saved.get(0).id;
        if (streamingCard != null) {
            addActions(streamingCard, out, id, source, used);
        }
        loadRecents();
        scrollDown();
    }

    private void failRun(String message) {
        record(assistant == null ? "" : assistant.name(), lastText, message, false);
        setBusy(false);
        if (streamingCard == null) {
            return;
        }
        streamingCard.removeAllViews();
        TextView note = Ui.label(this, message == null || message.isEmpty()
                ? getString(R.string.no_result) : message);
        note.setTextSize(14f);
        note.setLineSpacing(Ui.dp(this, 3), 1f);
        streamingCard.addView(note);

        if (message != null && message.contains("cannot read images")) {
            final String alternative = ModelSuggestions.visionModel(EnginePrefs.baseUrl(this));
            if (alternative != null) {
                TextView switchModel = action("Switch to " + alternative, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        EnginePrefs.setCloudModel(ChatActivity.this, alternative);
                        assistant = EngineRouter.forCurrentEngine(ChatActivity.this);
                        streamingCard.removeAllViews();
                        TextView bubble = new TextView(ChatActivity.this);
                        bubble.setText(getString(R.string.thinking));
                        bubble.setTextSize(15f);
                        bubble.setTextColor(SignatureTheme.onSurface(ChatActivity.this));
                        streamingCard.addView(bubble);
                        streamingBubble = bubble;
                        startRun(lastText, lastMode);
                    }
                });
                switchModel.setTextColor(SignatureTheme.accent(this));
                streamingCard.addView(switchModel);
            }
        }

        TextView retry = action(getString(R.string.retry), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                streamingCard.removeAllViews();
                TextView bubble = new TextView(ChatActivity.this);
                bubble.setText(getString(R.string.thinking));
                bubble.setTextSize(15f);
                bubble.setTextColor(SignatureTheme.onSurface(ChatActivity.this));
                streamingCard.addView(bubble);
                streamingBubble = bubble;
                startRun(lastText, lastMode);
            }
        });
        retry.setTextColor(SignatureTheme.accent(this));
        streamingCard.addView(retry);
    }

    private void stop() {
        runToken++;
        if (running != null) {
            running.cancel();
        }
        setBusy(false);
        String partial = buffer.toString().trim();
        if (partial.isEmpty()) {
            return;
        }
        if (streamingBubble != null) {
            renderInto(streamingBubble, partial);
        }
        store.add(lastMode, lastText, partial, threadId);
        List<Store.Entry> saved = store.list();
        String id = saved.isEmpty() ? null : saved.get(0).id;
        if (streamingCard != null) {
            addActions(streamingCard, partial, id, lastText, lastMode);
        }
        loadRecents();
    }

    private void shortenAgain(String result) {
        addUserTurn(getString(R.string.shorter));
        addAssistantTurn(getString(R.string.thinking));
        startRun(result, Mode.SHORTEN);
    }

    private void setBusy(boolean value) {
        busy = value;
        if (sendButton == null) {
            return;
        }
        sendButton.setText(value ? "\u25A0" : "\u2191");
        sendButton.setTextSize(value ? 12f : 18f);
        sendButton.setBackground(circleBackground(SignatureTheme.accent(this)));
    }

    /** Picks up unsent text left behind when the app was closed. */
    private void restoreDraft() {
        String draft = EnginePrefs.draftText(this);
        if (draft == null || draft.trim().isEmpty() || input == null) {
            return;
        }
        if (input.getText().length() > 0) {
            return;
        }
        input.setText(draft);
        input.setSelection(input.getText().length());
        setMode(Mode.fromKey(EnginePrefs.draftMode(this)));
    }

    private void setMode(Mode value) {
        mode = value;
        if (modePill != null) {
            modePill.setText(getString(labelFor(value)));
            Ui.stylePill(this, modePill, true);
        }
    }

    /** The "+" sheet: camera, photos, files — and the job list underneath. */
    private void showComposerMenu() {
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 8);
        sheet.setPadding(0, pad, 0, pad);

        final AlertDialog[] holder = new AlertDialog[1];
        sheet.addView(sheetRow(R.drawable.ic_camera, getString(R.string.sheet_camera),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        holder[0].dismiss();
                        takePhoto();
                    }
                }));
        sheet.addView(sheetRow(R.drawable.ic_image, getString(R.string.sheet_photos),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        holder[0].dismiss();
                        pickPhoto();
                    }
                }));
        sheet.addView(sheetRow(R.drawable.ic_attach, getString(R.string.sheet_files),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        holder[0].dismiss();
                        pickFile();
                    }
                }));
        sheet.addView(sheetRow(R.drawable.ic_image, getString(R.string.read_text), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                holder[0].dismiss();
                readTextFromPhoto = true;
                pickPhoto();
            }
        }));
        sheet.addView(sheetRow(R.drawable.ic_plug, getString(R.string.plugins),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        holder[0].dismiss();
                        explain(R.string.plugins, R.string.plugins_note);
                    }
                }));
        sheet.addView(sheetRow(R.drawable.ic_brain,
                getString(R.string.think_harder) + (thinkHarder ? " \u00b7 " + getString(R.string.on) : ""),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        thinkHarder = !thinkHarder;
                        holder[0].dismiss();
                        toast(thinkHarder ? getString(R.string.think_on) : getString(R.string.think_off));
                    }
                }));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.sheet_title)
                .setView(sheet)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        holder[0] = dialog;
        dialog.show();
    }

    /** A circular icon tile and a bold label, as the reference sheet does it. */
    private View sheetRow(int iconRes, String label, View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        row.setOnClickListener(listener);

        LinearLayout tile = new LinearLayout(this);
        tile.setGravity(Gravity.CENTER);
        GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(SignatureTheme.soft(SignatureTheme.accent(this), 0x26));
        tile.setBackground(disc);

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setContentDescription(label);
        icon.setColorFilter(SignatureTheme.onSurface(this));
        tile.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
        row.addView(tile, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

        TextView text = new TextView(this);
        text.setText(label);
        text.setTextSize(16f);
        text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        text.setTextColor(SignatureTheme.onSurface(this));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.leftMargin = Ui.dp(this, 18);
        row.addView(text, params);
        return row;
    }

    private void takePhoto() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        pendingCameraUri = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "nijatva-" + System.currentTimeMillis() + ".jpg");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            try {
                pendingCameraUri = getContentResolver()
                        .insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            } catch (Exception ignored) {
                pendingCameraUri = null;
            }
            if (pendingCameraUri != null) {
                intent.putExtra(MediaStore.EXTRA_OUTPUT, pendingCameraUri);
            }
        }
        try {
            startActivityForResult(intent, REQUEST_CAMERA);
        } catch (Exception e) {
            toast(getString(R.string.camera_failed));
        }
    }

    /**
     * Sends the attached photo with a transcription instruction. This is the only way to read text
     * out of an image in this build: on-device OCR is not linked, and the suite's index refuses any
     * APK that carries Google Play Services, which is what ML Kit would pull in.
     */
    /**
     * Reads text out of the attached photo. On-device first, because it needs no key and no network;
     * a vision model is the fallback when the device reader finds nothing.
     */
    private void transcribePendingImage() {
        if (pendingImage == null) {
            return;
        }
        final String image = pendingImage;
        if (!TesseractOcr.isBundled(this)) {
            transcribeWithVision(image);
            return;
        }
        toast(getString(R.string.read_text_working));
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String text = TesseractOcr.extract(ChatActivity.this, ImageUtil.bitmap(image));
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (text != null) {
                            input.setText(text);
                            input.setSelection(input.getText().length());
                            toast(getString(R.string.read_text_done));
                        } else {
                            transcribeWithVision(image);
                        }
                    }
                });
            }
        }).start();
    }

    /** The old path: send the image to a model that can read it. */
    private void transcribeWithVision(String image) {
        if (!(EngineRouter.forCurrentEngine(this) instanceof CloudAssistant)) {
            toast(getString(R.string.read_text_nothing));
            return;
        }
        input.setText(getString(R.string.read_text_ask));
        input.setSelection(input.getText().length());
        setMode(Mode.CHAT);
        send();
    }

    private void pickPhoto() {
        Intent intent;
        if (Build.VERSION.SDK_INT >= 33) {
            intent = new Intent(MediaStore.ACTION_PICK_IMAGES);
        } else {
            intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
        }
        intent.setType("image/*");
        try {
            startActivityForResult(intent, REQUEST_PHOTO);
        } catch (Exception e) {
            toast(getString(R.string.image_failed));
        }
    }

    private void setPendingImage(String dataUrl) {
        if (dataUrl == null) {
            toast(getString(R.string.image_failed));
            return;
        }
        pendingImage = dataUrl;
        attachChip.setText(getString(R.string.image_attached) + "  \u2715");
        attachChip.setVisibility(View.VISIBLE);
    }

    private void clearPendingImage() {
        pendingImage = null;
        if (attachChip != null) {
            attachChip.setVisibility(View.GONE);
        }
    }

    /** A text file through SAF: no storage permission, no copy of the file kept. */
    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "text/plain", "text/markdown", "text/csv", "application/json", "text/*"});
        try {
            startActivityForResult(intent, REQUEST_FILE);
        } catch (Exception e) {
            toast(getString(R.string.attach_failed));
        }
    }

    private void readPickedFile(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                toast(getString(R.string.attach_failed));
                return;
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            int total = 0;
            while ((read = in.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
                total += read;
                if (total > 400_000) {
                    break;
                }
            }
            String text = new String(buffer.toByteArray(), Charset.forName("UTF-8"));
            if (text.trim().isEmpty()) {
                toast(getString(R.string.attach_empty));
                return;
            }
            input.setText(text.length() > 200_000 ? text.substring(0, 200_000) : text);
            input.setSelection(input.getText().length());
        } catch (Exception e) {
            toast(getString(R.string.attach_failed));
        }
    }

    private void openRequestedEntry(Intent intent) {
        if (intent == null) {
            return;
        }
        String id = intent.getStringExtra(EXTRA_ENTRY);
        if (id == null) {
            return;
        }
        for (Store.Entry entry : store.list()) {
            if (entry.id.equals(id)) {
                openThread(entry.thread);
                return;
            }
        }
    }

    private void showModeMenu() {
        final Mode[] values = Mode.values();
        String[] labels = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            labels[i] = getString(labelFor(values[i]));
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.mode_label)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        setMode(values[which]);
                    }
                })
                .show();
    }

    private void speak() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_prompt));
        try {
            startActivityForResult(intent, REQUEST_SPEECH);
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.no_recogniser));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) {
            return;
        }
        if (requestCode == REQUEST_EXPORT) {
            writeExport(data.getData());
            return;
        }
        if (requestCode == REQUEST_CAMERA) {
            if (pendingCameraUri != null) {
                setPendingImage(ImageUtil.dataUrl(this, pendingCameraUri));
            } else if (data.getExtras() != null && data.getExtras().get("data") instanceof Bitmap) {
                setPendingImage(ImageUtil.dataUrl((Bitmap) data.getExtras().get("data")));
            }
            pendingCameraUri = null;
            return;
        }
        if (requestCode == REQUEST_PHOTO) {
            Uri uri = data.getData();
            if (uri != null) {
                setPendingImage(ImageUtil.dataUrl(this, uri));
                if (readTextFromPhoto) {
                    readTextFromPhoto = false;
                    transcribePendingImage();
                }
            } else {
                readTextFromPhoto = false;
            }
            return;
        }
        if (requestCode == REQUEST_FILE) {
            Uri uri = data.getData();
            if (uri != null) {
                readPickedFile(uri);
            }
            return;
        }
        if (requestCode != REQUEST_SPEECH) {
            return;
        }
        ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (results != null && !results.isEmpty()) {
            input.setText(results.get(0));
            input.setSelection(input.getText().length());
        }
    }

    private void open(Store.Entry entry) {
        openThread(entry.thread);
    }

    /** Answers are Markdown; a plain-text engine answer is one paragraph and renders unchanged. */
    private void renderInto(TextView view, String text) {
        if (text == null) {
            view.setText("");
            return;
        }
        if (text.length() > 20000) {
            view.setText(text);
            return;
        }
        view.setText(Markdown.render(this, text));
    }

    private void speak(String text) {
        if (!ttsReady) {
            toast(getString(R.string.no_speech));
            return;
        }
        tts.setLanguage(Locale.getDefault());
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nijatva");
    }

    private void chooseProject(final String entryId) {
        final List<String> names = store.projects();
        names.add(0, getString(R.string.no_project));
        new AlertDialog.Builder(this)
                .setTitle(R.string.move_to_project)
                .setItems(names.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.setProject(entryId, which == 0 ? "" : names.get(which));
                        toast(getString(R.string.moved));
                    }
                })
                .show();
    }

    /** True while the reader is looking at the newest text, not scrolling back through old turns. */
    private boolean nearBottom() {
        View child = scroll.getChildAt(0);
        if (child == null) {
            return true;
        }
        int distance = child.getBottom() - (scroll.getHeight() + scroll.getScrollY());
        return distance < Ui.dp(this, 96);
    }

    private void scrollDown() {
        if (!nearBottom()) {
            return;
        }
        scroll.post(new Runnable() {
            @Override
            public void run() {
                scroll.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    // ------------------------------------------------------------------ helpers

    private TextView circle(String glyph, int background, int foreground, int sizeDp, boolean outlined) {
        TextView view = new TextView(this);
        view.setText(glyph);
        view.setTextSize(18f);
        view.setGravity(Gravity.CENTER);
        view.setTextColor(foreground);
        view.setBackground(outlined
                ? Ui.outlined(this, 0x00000000, SignatureTheme.hairline(this), 20)
                : circleBackground(background));
        view.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, sizeDp), Ui.dp(this, sizeDp)));
        return view;
    }

    private GradientDrawable circleBackground(int colour) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(colour);
        return drawable;
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private int labelFor(Mode value) {
        switch (value) {
            case CHAT:
                return R.string.mode_chat;
            case BULLETS:
                return R.string.mode_bullets;
            case CLEAN:
                return R.string.mode_clean;
            case SHORTEN:
                return R.string.mode_shorten;
            case REPLY:
                return R.string.mode_reply;
            case ACTIONS:
                return R.string.mode_actions;
            case SUMMARISE:
            default:
                return R.string.mode_summarise;
        }
    }
}
