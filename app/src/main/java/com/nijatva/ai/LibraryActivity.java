package com.nijatva.ai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Everything saved, with a search box and three ways to look at it: all, starred, by project. */
public class LibraryActivity extends Activity {

    private static final int TAB_ALL = 0;
    private static final int TAB_STARRED = 1;
    private static final int TAB_PROJECTS = 2;

    private Store store;
    private LinearLayout listView;
    private LinearLayout tabRow;
    private LinearLayout projectRow;
    private EditText search;
    private int tab = TAB_ALL;
    private String project = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SignatureTheme.applyTo(this);
        store = new Store(this);
        int requested = getIntent().getIntExtra("tab", TAB_ALL);
        if (requested == TAB_PROJECTS) {
            tab = TAB_PROJECTS;
        }
        setContentView(buildScreen());
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private View buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(SignatureTheme.background(this));
        root.setFitsSystemWindows(true);
        root.addView(topBar());

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 8));

        search = new EditText(this);
        search.setHint(R.string.search_hint);
        search.setHintTextColor(SignatureTheme.muted(this));
        search.setTextColor(SignatureTheme.onSurface(this));
        search.setTextSize(15f);
        search.setSingleLine(true);
        search.setBackground(Ui.outlined(this, SignatureTheme.surface(this),
                SignatureTheme.hairline(this), 22));
        search.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                render();
            }
        });
        content.addView(search);

        tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tabParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabParams.topMargin = Ui.dp(this, 12);
        content.addView(tabRow, tabParams);

        projectRow = new LinearLayout(this);
        projectRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams projectParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        projectParams.topMargin = Ui.dp(this, 10);
        content.addView(projectRow, projectParams);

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

    private View topBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 6));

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
        bar.addView(Ui.title(this, getString(R.string.library_title), 20f));
        return bar;
    }

    // ------------------------------------------------------------------- render

    private void render() {
        if (listView == null) {
            return;
        }
        renderTabs();
        renderProjects();

        listView.removeAllViews();
        List<Store.Entry> entries = currentEntries();
        if (entries.isEmpty()) {
            TextView empty = Ui.label(this, getString(R.string.library_empty));
            empty.setTextSize(14f);
            empty.setLineSpacing(Ui.dp(this, 4), 1f);
            listView.addView(empty);
            return;
        }
        SimpleDateFormat format = new SimpleDateFormat("d MMM, HH:mm", Locale.getDefault());
        for (Store.Entry entry : entries) {
            listView.addView(card(entry, format));
        }
    }

    private void renderTabs() {
        tabRow.removeAllViews();
        tabRow.addView(tabPill(getString(R.string.tab_all), TAB_ALL));
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gap.leftMargin = Ui.dp(this, 8);
        tabRow.addView(tabPill(getString(R.string.tab_starred), TAB_STARRED), gap);
        LinearLayout.LayoutParams gap2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gap2.leftMargin = Ui.dp(this, 8);
        tabRow.addView(tabPill(getString(R.string.tab_projects), TAB_PROJECTS), gap2);
    }

    private View tabPill(String text, final int value) {
        TextView pill = Ui.pill(this, text, tab == value);
        pill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tab = value;
                project = "";
                render();
            }
        });
        return pill;
    }

    private void renderProjects() {
        projectRow.removeAllViews();
        if (tab != TAB_PROJECTS) {
            projectRow.setVisibility(View.GONE);
            return;
        }
        projectRow.setVisibility(View.VISIBLE);

        TextView add = Ui.pill(this, "+ " + getString(R.string.project_new), false);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askName();
            }
        });
        projectRow.addView(add);

        for (final String name : store.projects()) {
            TextView chip = Ui.pill(this, name, name.equals(project));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.leftMargin = Ui.dp(this, 8);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    project = name.equals(project) ? "" : name;
                    render();
                }
            });
            chip.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    projectMenu(name);
                    return true;
                }
            });
            projectRow.addView(chip, params);
        }
    }

    private List<Store.Entry> currentEntries() {
        String query = search == null ? "" : search.getText().toString();
        List<Store.Entry> base;
        if (tab == TAB_STARRED) {
            base = store.starred();
        } else if (tab == TAB_PROJECTS && !project.isEmpty()) {
            base = store.inProject(project);
        } else {
            base = store.list();
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return base;
        }
        List<Store.Entry> filtered = new ArrayList<>();
        for (Store.Entry entry : base) {
            if (entry.input.toLowerCase(Locale.ROOT).contains(needle)
                    || entry.output.toLowerCase(Locale.ROOT).contains(needle)
                    || entry.project.toLowerCase(Locale.ROOT).contains(needle)) {
                filtered.add(entry);
            }
        }
        return filtered;
    }

    /** Stored runs keep the mode key; the screen shows the name a person reads. */
    private String modeLabel(String key) {
        if ("chat".equals(key)) {
            return getString(R.string.mode_chat);
        }
        if ("summarise".equals(key)) {
            return getString(R.string.mode_summarise);
        }
        if ("bullets".equals(key)) {
            return getString(R.string.mode_bullets);
        }
        if ("clean".equals(key)) {
            return getString(R.string.mode_clean);
        }
        if ("shorten".equals(key)) {
            return getString(R.string.mode_shorten);
        }
        if ("reply".equals(key)) {
            return getString(R.string.mode_reply);
        }
        if ("actions".equals(key)) {
            return getString(R.string.mode_actions);
        }
        return key;
    }

    private View card(final Store.Entry entry, SimpleDateFormat format) {
        LinearLayout card = Ui.card(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = Ui.dp(this, 10);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView modeView = Ui.label(this, modeLabel(entry.mode));
        modeView.setTextColor(SignatureTheme.accent(this));
        modeView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        head.addView(modeView);

        if (!entry.project.isEmpty()) {
            TextView projectView = Ui.label(this, "  ·  " + entry.project);
            projectView.setTextSize(12f);
            head.addView(projectView);
        }

        View spacer = new View(this);
        head.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        if (entry.starred) {
            TextView star = Ui.label(this, "\u2605");
            star.setTextColor(SignatureTheme.accent(this));
            head.addView(star);
        }
        TextView when = Ui.label(this, format.format(new Date(entry.at)));
        when.setTextSize(12f);
        when.setPadding(Ui.dp(this, 8), 0, 0, 0);
        head.addView(when);
        card.addView(head);

        TextView preview = new TextView(this);
        preview.setText(TextUtil.trimTo(entry.output, 200));
        preview.setTextColor(SignatureTheme.onSurface(this));
        preview.setTextSize(14f);
        preview.setLineSpacing(Ui.dp(this, 4), 1f);
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        previewParams.topMargin = Ui.dp(this, 8);
        card.addView(preview, previewParams);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LibraryActivity.this, ChatActivity.class);
                intent.putExtra(ChatActivity.EXTRA_ENTRY, entry.id);
                startActivity(intent);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                entryMenu(entry);
                return true;
            }
        });
        card.setLayoutParams(params);
        return card;
    }

    // ------------------------------------------------------------------ actions

    private void entryMenu(final Store.Entry entry) {
        final String[] items = {
                getString(entry.starred ? R.string.unstar : R.string.star),
                getString(R.string.move_to_project),
                getString(R.string.delete)
        };
        new AlertDialog.Builder(this)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            store.setStarred(entry.id, !entry.starred);
                            render();
                        } else if (which == 1) {
                            chooseProject(entry);
                        } else {
                            store.delete(entry.id);
                            render();
                            Toast.makeText(LibraryActivity.this, R.string.deleted, Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .show();
    }

    private void chooseProject(final Store.Entry entry) {
        final List<String> names = store.projects();
        names.add(0, getString(R.string.no_project));
        new AlertDialog.Builder(this)
                .setTitle(R.string.move_to_project)
                .setItems(names.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        store.setProject(entry.id, which == 0 ? "" : names.get(which));
                        render();
                    }
                })
                .show();
    }

    private void projectMenu(final String name) {
        String[] items = {getString(R.string.rename), getString(R.string.delete)};
        new AlertDialog.Builder(this)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            askName(name);
                        } else {
                            store.deleteProject(name);
                            project = "";
                            render();
                        }
                    }
                })
                .show();
    }

    private void askName() {
        askName(null);
    }

    private void askName(final String existing) {
        final EditText field = new EditText(this);
        field.setHint(R.string.project_name);
        field.setTextColor(SignatureTheme.onSurface(this));
        field.setHintTextColor(SignatureTheme.muted(this));
        if (existing != null) {
            field.setText(existing);
        }
        new AlertDialog.Builder(this)
                .setTitle(existing == null ? R.string.project_new : R.string.rename)
                .setView(field)
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String name = field.getText().toString().trim();
                        if (name.isEmpty()) {
                            return;
                        }
                        if (existing == null) {
                            store.addProject(name);
                            project = name;
                        } else {
                            store.renameProject(existing, name);
                            project = name;
                        }
                        render();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
