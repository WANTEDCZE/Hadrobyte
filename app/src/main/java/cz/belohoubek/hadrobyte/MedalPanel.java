package cz.belohoubek.hadrobyte;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import cz.belohoubek.hadrobyte.game.Achievements;
import cz.belohoubek.hadrobyte.game.Achievements.Badge;

/** Read-only snapshot of the collection. Open only when play is paused. */
@android.annotation.SuppressLint("ViewConstructor") // Built in code with a snapshot, never inflated from XML.
final class MedalPanel extends LinearLayout {
    private final GameTheme theme;
    private final boolean cs;
    private final Achievements medals;
    private final int earned, fresh;
    private final Button[] tabs = new Button[2], filters = new Button[3];
    private final LinearLayout summary, options, collection;
    private final ScrollView list, numbers;
    private int filter;
    private boolean stats;

    MedalPanel(Context context, GameTheme theme, boolean cs, Achievements medals, int fresh,
               View statistics, View close) {
        super(context);
        this.theme = theme;
        this.cs = cs;
        this.medals = medals;
        this.earned = medals.earned();
        this.fresh = fresh;
        setOrientation(VERTICAL);
        setId(R.id.medal_panel);
        setPadding(dp(13), dp(8), dp(13), dp(10));

        LinearLayout nav = row();
        tabs[0] = control(nav, R.id.medal_collection, cs ? "Úspěchy" : "Achievements", () -> select(false));
        tabs[1] = control(nav, R.id.medal_stats, cs ? "Statistiky" : "Statistics", () -> select(true));
        nav.addView(close, dp(48), dp(48));
        addView(nav, -1, dp(48));

        summary = row();
        summary.setId(R.id.medal_summary);
        summary.setPadding(dp(4), dp(4), dp(4), dp(6));
        TextView total = text(Integer.bitCount(earned) + " / 32", 19, theme.paper, true);
        total.setId(R.id.badge_summary);
        fit(total, 19);
        total.setContentDescription((cs ? "Získané úspěchy " : "Unlocked achievements ") + total.getText());
        summary.addView(total, new LayoutParams(0, -2, 1.65f));
        for (int i = 0; i < 4; i++) {
            TextView count = text("◆ " + count(i) + "/8", 12, MedalDrawable.tint(i), true);
            fit(count, 12);
            count.setContentDescription(tier(i) + " " + count(i) + " / 8");
            count.setGravity(Gravity.END);
            summary.addView(count, new LayoutParams(0, -2, 1));
        }
        addView(summary, -1, dp(44));

        options = row();
        filters[0] = control(options, R.id.medal_all, cs ? "Všechny" : "All", () -> filter(0));
        filters[1] = control(options, R.id.medal_earned, cs ? "Získané" : "Earned", () -> filter(1));
        filters[2] = control(options, R.id.medal_locked, cs ? "Nezískané" : "Locked", () -> filter(2));
        addView(options, -1, dp(48));

        list = scroll();
        list.setId(R.id.medal_list);
        collection = column();
        list.addView(collection);
        numbers = scroll();
        numbers.addView(statistics);
        select(false);
        filter(0);
    }

    private int dp(int size) { return Math.round(size * getResources().getDisplayMetrics().density); }
    private LinearLayout row() {
        LinearLayout view = new LinearLayout(getContext());
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }
    private LinearLayout column() {
        LinearLayout view = new LinearLayout(getContext());
        view.setOrientation(VERTICAL);
        return view;
    }
    private ScrollView scroll() {
        ScrollView view = new ScrollView(getContext());
        view.setVerticalScrollBarEnabled(false);
        view.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
        addView(view, new LayoutParams(-1, 0, 1));
        return view;
    }
    private TextView text(String title, int size, int color, boolean bold) {
        TextView view = new TextView(getContext());
        view.setText(title);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        view.setFontFeatureSettings("tnum");
        return view;
    }
    private void fit(TextView view, int max) {
        view.setMaxLines(1);
        view.setAutoSizeTextTypeUniformWithConfiguration(dp(9), dp(max), 1, TypedValue.COMPLEX_UNIT_PX);
    }
    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        if (stroke != 0) bg.setStroke(dp(1), stroke);
        return bg;
    }
    private Button control(LinearLayout row, int id, String title, Runnable action) {
        Button b = new Button(getContext());
        b.setId(id);
        b.setText(title);
        b.setAllCaps(false);
        b.setPadding(dp(4), 0, dp(4), 0);
        b.setSoundEffectsEnabled(false);
        b.setStateListAnimator(null);
        b.setLetterSpacing(0);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        fit(b, row == options ? 12 : 16);
        b.setOnClickListener(v -> action.run());
        LayoutParams size = new LayoutParams(0, dp(48), 1);
        size.setMargins(dp(2), 0, dp(2), 0);
        row.addView(b, size);
        return b;
    }
    private void style(Button[] group, int selected) {
        for (int i = 0; i < group.length; i++) {
            boolean on = selected == i;
            Button b = group[i];
            b.setSelected(on);
            b.setTextColor(on ? (group == filters ? theme.primaryText : theme.accent) : theme.muted);
            int color = group == tabs ? (on ? theme.buttonTop : 0) : (on ? theme.accent : theme.buttonBottom);
            b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),
                    shape(color, 12, 0), shape(Color.WHITE, 12, 0)));
        }
    }
    private void select(boolean statistics) {
        stats = statistics;
        style(tabs, stats ? 1 : 0);
        list.setVisibility(stats ? GONE : VISIBLE);
        options.setVisibility(stats ? GONE : VISIBLE);
        numbers.setVisibility(stats ? VISIBLE : GONE);
        compact(getHeight());
    }
    private void compact(int height) {
        summary.setVisibility(stats || (height > 0 && height < dp(375)) ? GONE : VISIBLE);
    }
    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        compact(h);
    }

    private String tier(int tier) {
        switch (tier) {
            case 0: return cs ? "Bronzové" : "Bronze";
            case 1: return cs ? "Stříbrné" : "Silver";
            case 2: return cs ? "Zlaté" : "Gold";
            default: return cs ? "Legendární" : "Legendary";
        }
    }
    private int count(int tier) { return Integer.bitCount((earned >>> (tier * 8)) & 255); }

    private void filter(int type) {
        filter = type;
        style(filters, filter);
        collection.removeAllViews();
        int last = -1;
        for (Badge badge : Badge.values()) {
            boolean done = (earned & badge.bit()) != 0;
            if ((filter == 1 && !done) || (filter == 2 && done)) continue;
            int tier = badge.tier();
            if (tier != last) {
                last = tier;
                TextView heading = text(tier(tier) + "   " + count(tier) + " / 8", 14, MedalDrawable.tint(tier), true);
                heading.setAccessibilityHeading(true);
                heading.setPadding(dp(5), dp(15), 0, dp(4));
                collection.addView(heading);
            }
            collection.addView(card(badge, done));
        }
        if (last == -1) {
            TextView message = text(filter == 1
                    ? (cs ? "Sněz první sousto a dohraj hru." : "Eat your first bite and finish a game.")
                    : (cs ? "Máš všech 32 úspěchů!" : "All 32 achievements unlocked!"), 16, theme.paper, true);
            message.setGravity(Gravity.CENTER);
            message.setPadding(dp(18), dp(40), dp(18), dp(20));
            collection.addView(message);
        }
        list.scrollTo(0, 0);
    }

    private View card(Badge b, boolean done) {
        int accent = MedalDrawable.tint(b.tier());
        boolean recent = done && (fresh & b.bit()) != 0;
        LinearLayout card = row();
        LayoutParams size = new LayoutParams(-1, -2);
        size.topMargin = dp(6);
        card.setLayoutParams(size);
        card.setMinimumHeight(dp(74));
        card.setPadding(dp(10), dp(10), dp(12), dp(10));
        card.setBackground(shape(theme.buttonBottom, 14, recent ? accent : 0));
        ImageView icon = new ImageView(getContext());
        icon.setImageDrawable(new MedalDrawable(b, done));
        card.addView(icon, dp(44), dp(44));
        LinearLayout body = column();
        body.setPadding(dp(11), 0, 0, 0);
        card.addView(body, new LayoutParams(0, -2, 1));
        LinearLayout title = row();
        title.addView(text(b.title(cs), 15, theme.paper, true), new LayoutParams(0, -2, 1));
        int progress = medals.value(b);
        String status = done ? (recent ? (cs ? "NOVÉ  ✓" : "NEW  ✓") : "✓")
                : progress + "/" + b.target + (b.seconds() ? " s" : "");
        TextView value = text(status, done && !recent ? 17 : 11, done ? accent : theme.muted, true);
        value.setPadding(dp(5), 0, 0, 0);
        title.addView(value);
        body.addView(title);
        TextView description = text(b.goal(cs), 12, done ? theme.paper : theme.muted, false);
        description.setPadding(0, dp(3), 0, 0);
        body.addView(description);
        if (!done && b.target > 1) {
            LinearLayout track = row();
            track.setBackground(shape(theme.background, 2, 0));
            View fill = new View(getContext());
            fill.setBackground(shape(accent, 2, 0));
            track.setWeightSum(b.target);
            track.addView(fill, new LayoutParams(0, -1, progress));
            LayoutParams params = new LayoutParams(-1, dp(4));
            params.topMargin = dp(7);
            body.addView(track, params);
        }
        card.setScreenReaderFocusable(true);
        card.setContentDescription(b.title(cs) + ". " + b.goal(cs) + " " +
                (done ? (cs ? "Získáno" : "Earned") : status));
        return card;
    }
}
