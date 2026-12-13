package com.vivo.aboutphonevideo;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Authentic iOS 18/26 Dark Mode UI components drawn with pure Android Canvas/Views.
 * Zero external dependencies, crisp at any DPI, and immune to Vivo Dark Mode inversion.
 */
public final class IosWidgets {
    // Official iOS Dark Mode System Palette
    public static final int COLOR_BG_GROUPED = 0xFF000000;
    public static final int COLOR_CARD = 0xFF1C1C1E;
    public static final int COLOR_CARD_ELEVATED = 0xFF2C2C2E;
    public static final int COLOR_CARD_STROKE = 0x16FFFFFF;
    public static final int COLOR_SEPARATOR = 0xFF38383A;
    public static final int COLOR_NAV_BAR = 0xEB121214;

    public static final int COLOR_LABEL_PRIMARY = 0xFFFFFFFF;
    public static final int COLOR_LABEL_SECONDARY = 0xFF8E8E93;
    public static final int COLOR_LABEL_TERTIARY = 0xFF636366;

    public static final int COLOR_IOS_BLUE = 0xFF0A84FF;
    public static final int COLOR_IOS_GREEN = 0xFF30D158;
    public static final int COLOR_IOS_RED = 0xFFFF453A;
    public static final int COLOR_IOS_ORANGE = 0xFFFF9F0A;
    public static final int COLOR_IOS_YELLOW = 0xFFFFD60A;
    public static final int COLOR_IOS_PURPLE = 0xFFBF5AF2;
    public static final int COLOR_IOS_INDIGO = 0xFF5E5CE6;
    public static final int COLOR_IOS_TEAL = 0xFF64D2FF;
    public static final int COLOR_IOS_PINK = 0xFFFF375F;

    public static final int ICON_CHECK = 1;
    public static final int ICON_ALERT = 2;
    public static final int ICON_MEDIA = 3;
    public static final int ICON_WALLPAPER = 4;
    public static final int ICON_SPARKLES = 5;
    public static final int ICON_CPU = 6;
    public static final int ICON_PERSON = 7;
    public static final int ICON_BOOK = 8;
    public static final int ICON_INFO = 9;
    public static final int ICON_GLOBE = 10;
    public static final int ICON_LINK = 11;
    public static final int ICON_LAYER_BG = 12;
    public static final int ICON_LAYER_BORDER = 13;
    public static final int ICON_LAYER_TEXT = 14;
    public static final int ICON_BATTERY = 15;

    private IosWidgets() {}

    public static int dp(Context ctx, float value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics()));
    }

    public static float dpF(Context ctx, float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics());
    }

    public static TextView createSectionHeader(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text.toUpperCase());
        tv.setTextColor(COLOR_LABEL_SECONDARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setLetterSpacing(0.03f);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setPadding(dp(ctx, 16), dp(ctx, 20), dp(ctx, 16), dp(ctx, 7));
        return tv;
    }

    public static TextView createSectionFooter(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(COLOR_LABEL_SECONDARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setLineSpacing(dpF(ctx, 2f), 1.0f);
        tv.setPadding(dp(ctx, 16), dp(ctx, 7), dp(ctx, 16), dp(ctx, 4));
        return tv;
    }

    public static LinearLayout createGroupedCard(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dpF(ctx, 16f));
        bg.setColor(COLOR_CARD);
        bg.setStroke(Math.max(1, dp(ctx, 0.5f)), COLOR_CARD_STROKE);
        card.setBackground(bg);
        card.setClipToOutline(true);
        return card;
    }

    public static View createHairline(Context ctx, int insetStartDp) {
        View line = new View(ctx);
        line.setBackgroundColor(COLOR_SEPARATOR);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 0.5f)));
        lp.leftMargin = dp(ctx, insetStartDp);
        line.setLayoutParams(lp);
        return line;
    }

    public static void attachTouchDim(View v) {
        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().alpha(0.58f).setDuration(75).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().alpha(1.0f).setDuration(140).start();
                    break;
            }
            return false;
        });
    }

    public static TextView createIosButton(Context ctx, String label, int bgColor, int textColor, View.OnClickListener listener) {
        TextView btn = new TextView(ctx);
        btn.setText(label);
        btn.setTextColor(textColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        btn.setSingleLine(true);
        btn.setEllipsize(TextUtils.TruncateAt.END);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(ctx, 12), dp(ctx, 11), dp(ctx, 12), dp(ctx, 11));

        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dpF(ctx, 12f));
        gd.setColor(bgColor);
        btn.setBackground(gd);
        btn.setClickable(true);
        btn.setFocusable(true);
        attachTouchDim(btn);
        btn.setOnClickListener(listener);
        return btn;
    }

    public static LinearLayout createActionRow(Context ctx, String label, int textColor, boolean showChevron, View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 16), dp(ctx, 13), dp(ctx, 16), dp(ctx, 13));
        row.setClickable(true);
        row.setFocusable(true);

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(textColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        tv.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (showChevron) {
            TextView chev = new TextView(ctx);
            chev.setText("\u203A");
            chev.setTextColor(COLOR_LABEL_TERTIARY);
            chev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
            chev.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            row.addView(chev);
        }

        attachTouchDim(row);
        row.setOnClickListener(listener);
        return row;
    }

    public static LinearLayout createCardHeaderRow(Context ctx, int iconType, int iconBgColor, String title, String subtitle) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 12));

        IosIconBadge badge = new IosIconBadge(ctx, iconType, iconBgColor);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(dp(ctx, 30), dp(ctx, 30));
        bLp.rightMargin = dp(ctx, 12);
        row.addView(badge, bLp);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(title);
        titleTv.setTextColor(COLOR_LABEL_PRIMARY);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        titleTv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        col.addView(titleTv);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView subTv = new TextView(ctx);
            subTv.setText(subtitle);
            subTv.setTextColor(COLOR_LABEL_SECONDARY);
            subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            subTv.setPadding(0, dp(ctx, 1), 0, 0);
            col.addView(subTv);
        }

        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    /**
     * Authentic iOS Segmented Control (UISegmentedControl).
     */
    public static final class IosSegmentedControl extends LinearLayout {
        public interface OnSelectedListener {
            void onSelected(int index);
        }

        private final TextView[] tabs;
        private int selectedIndex;
        private final OnSelectedListener listener;

        public IosSegmentedControl(Context ctx, String[] items, int initialIndex, OnSelectedListener listener) {
            super(ctx);
            this.selectedIndex = Math.max(0, Math.min(items.length - 1, initialIndex));
            this.listener = listener;
            this.tabs = new TextView[items.length];

            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            int p = dp(ctx, 3);
            setPadding(p, p, p, p);

            GradientDrawable trackBg = new GradientDrawable();
            trackBg.setCornerRadius(dpF(ctx, 10f));
            trackBg.setColor(0xFF2C2C2E);
            setBackground(trackBg);

            for (int i = 0; i < items.length; i++) {
                final int idx = i;
                TextView tv = new TextView(ctx);
                tv.setText(items[i]);
                tv.setGravity(Gravity.CENTER);
                tv.setSingleLine(true);
                tv.setEllipsize(TextUtils.TruncateAt.END);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, items.length >= 4 ? 12f : 13f);
                tv.setPadding(dp(ctx, 6), dp(ctx, 7), dp(ctx, 6), dp(ctx, 7));
                tv.setOnClickListener(v -> {
                    if (selectedIndex != idx) {
                        setSelectedIndex(idx, true);
                    }
                });
                tabs[i] = tv;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (i > 0) lp.leftMargin = dp(ctx, 2);
                addView(tv, lp);
            }
            refreshVisuals();
        }

        public void setSelectedIndex(int idx, boolean notify) {
            if (idx < 0 || idx >= tabs.length) return;
            this.selectedIndex = idx;
            refreshVisuals();
            if (notify && listener != null) {
                listener.onSelected(idx);
            }
        }

        private void refreshVisuals() {
            Context ctx = getContext();
            for (int i = 0; i < tabs.length; i++) {
                boolean active = (i == selectedIndex);
                TextView tv = tabs[i];
                tv.setTextColor(active ? COLOR_LABEL_PRIMARY : 0xFFB0B0B8);
                tv.setTypeface(Typeface.create("sans-serif-medium", active ? Typeface.BOLD : Typeface.NORMAL));
                if (active) {
                    GradientDrawable pill = new GradientDrawable();
                    pill.setCornerRadius(dpF(ctx, 8f));
                    pill.setColor(0xFF56565B);
                    pill.setStroke(Math.max(1, dp(ctx, 0.5f)), 0x24FFFFFF);
                    tv.setBackground(pill);
                } else {
                    tv.setBackground(null);
                }
            }
        }
    }

    /**
     * Authentic iOS UISwitch (51dp x 31dp smooth animated toggle with #30D158 green).
     */
    public static final class IosSwitch extends View {
        public interface OnCheckedChangeListener {
            void onCheckedChanged(IosSwitch sw, boolean isChecked);
        }

        private boolean checked;
        private float animProgress;
        private boolean pressed;
        private ValueAnimator animator;
        private OnCheckedChangeListener listener;

        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private final RectF thumbRect = new RectF();

        private final int wPx;
        private final int hPx;
        private final float padPx;

        public IosSwitch(Context ctx) {
            super(ctx);
            this.wPx = dp(ctx, 51);
            this.hPx = dp(ctx, 31);
            this.padPx = dpF(ctx, 2f);
            setClickable(true);
            setFocusable(true);
            RgbLogoEffect.disableVivoNightMode(this);

            thumbPaint.setColor(Color.WHITE);
            shadowPaint.setColor(0x38000000);
        }

        public boolean isChecked() {
            return checked;
        }

        public void setChecked(boolean value) {
            setChecked(value, true);
        }

        public void setChecked(boolean value, boolean notify) {
            boolean changed = (this.checked != value);
            this.checked = value;
            animateTo(value ? 1f : 0f);
            if (changed && notify && listener != null) {
                listener.onCheckedChanged(this, value);
            }
        }

        public void setCheckedSilent(boolean value) {
            this.checked = value;
            this.animProgress = value ? 1f : 0f;
            if (animator != null) animator.cancel();
            invalidate();
        }

        public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
            this.listener = l;
        }

        private void animateTo(float target) {
            if (animator != null) animator.cancel();
            animator = ValueAnimator.ofFloat(animProgress, target);
            animator.setDuration(190L);
            animator.setInterpolator(new DecelerateInterpolator(1.6f));
            animator.addUpdateListener(a -> {
                animProgress = (Float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(wPx, hPx);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) return false;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    pressed = true;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                    pressed = false;
                    setChecked(!checked, true);
                    playSoundEffect(android.view.SoundEffectConstants.CLICK);
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    pressed = false;
                    invalidate();
                    return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            RgbLogoEffect.disableCanvasNightMode(canvas);
            float w = getWidth();
            float h = getHeight();
            float radius = h / 2f;

            trackRect.set(0f, 0f, w, h);
            trackPaint.setColor(blendColors(0xFF39393D, COLOR_IOS_GREEN, animProgress));
            canvas.drawRoundRect(trackRect, radius, radius, trackPaint);

            float thumbSize = h - padPx * 2f;
            float stretch = pressed ? dpF(getContext(), 4f) : 0f;
            float thumbW = thumbSize + stretch;
            float travel = w - padPx * 2f - thumbW;
            float left = padPx + travel * animProgress;
            float top = padPx;

            // Soft drop shadow
            float shadowOff = dpF(getContext(), 1.2f);
            thumbRect.set(left, top + shadowOff, left + thumbW, top + thumbSize + shadowOff);
            canvas.drawRoundRect(thumbRect, thumbSize / 2f, thumbSize / 2f, shadowPaint);

            thumbRect.set(left, top, left + thumbW, top + thumbSize);
            canvas.drawRoundRect(thumbRect, thumbSize / 2f, thumbSize / 2f, thumbPaint);
        }

        private static int blendColors(int from, int to, float frac) {
            float inv = 1f - frac;
            int r = Math.round(Color.red(from) * inv + Color.red(to) * frac);
            int g = Math.round(Color.green(from) * inv + Color.green(to) * frac);
            int b = Math.round(Color.blue(from) * inv + Color.blue(to) * frac);
            return Color.rgb(r, g, b);
        }
    }

    /**
     * Authentic iOS UISlider (slim 4dp track + 24dp crisp white thumb, no Android SeekBar artifacts).
     */
    public static final class IosSlider extends View {
        public interface OnValueChangeListener {
            void onValueChanged(int value, boolean fromUser);
        }

        private int min = 0;
        private int max = 100;
        private int value = 50;
        private int accentColor = COLOR_IOS_BLUE;
        private boolean dragging;
        private OnValueChangeListener listener;

        private final Paint trackBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint trackActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();

        private final float trackH;
        private final float thumbR;
        private final int viewH;

        public IosSlider(Context ctx) {
            super(ctx);
            this.trackH = dpF(ctx, 4f);
            this.thumbR = dpF(ctx, 11.5f);
            this.viewH = dp(ctx, 32);
            RgbLogoEffect.disableVivoNightMode(this);

            trackBgPaint.setColor(0xFF3A3A3C);
            trackActivePaint.setColor(accentColor);
            thumbShadowPaint.setColor(0x45000000);
            thumbPaint.setColor(Color.WHITE);
        }

        public void setAccentColor(int color) {
            this.accentColor = color;
            trackActivePaint.setColor(color);
            invalidate();
        }

        public void setRange(int min, int max) {
            this.min = min;
            this.max = Math.max(min + 1, max);
            this.value = Math.max(this.min, Math.min(this.max, this.value));
            invalidate();
        }

        public void setValue(int val) {
            int clamped = Math.max(min, Math.min(max, val));
            if (this.value != clamped) {
                this.value = clamped;
                invalidate();
            }
        }

        public int getValue() {
            return value;
        }

        public void setOnValueChangeListener(OnValueChangeListener l) {
            this.listener = l;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            setMeasuredDimension(w, viewH);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) return false;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragging = true;
                    ViewParent parent = getParent();
                    if (parent != null) parent.requestDisallowInterceptTouchEvent(true);
                    updateFromX(event.getX());
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (dragging) {
                        updateFromX(event.getX());
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    ViewParent p = getParent();
                    if (p != null) p.requestDisallowInterceptTouchEvent(false);
                    invalidate();
                    return true;
            }
            return super.onTouchEvent(event);
        }

        private void updateFromX(float x) {
            float startX = thumbR + dpF(getContext(), 2f);
            float endX = getWidth() - startX;
            if (endX <= startX) return;
            float frac = Math.max(0f, Math.min(1f, (x - startX) / (endX - startX)));
            int next = min + Math.round(frac * (max - min));
            if (next != value) {
                value = next;
                invalidate();
                if (listener != null) {
                    listener.onValueChanged(value, true);
                }
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            RgbLogoEffect.disableCanvasNightMode(canvas);
            float w = getWidth();
            float cy = getHeight() / 2f;
            float padX = thumbR + dpF(getContext(), 2f);
            float usable = Math.max(1f, w - padX * 2f);
            float frac = (float) (value - min) / (float) Math.max(1, max - min);
            float thumbX = padX + usable * frac;

            trackRect.set(padX, cy - trackH / 2f, w - padX, cy + trackH / 2f);
            canvas.drawRoundRect(trackRect, trackH / 2f, trackH / 2f, trackBgPaint);

            trackRect.set(padX, cy - trackH / 2f, thumbX, cy + trackH / 2f);
            canvas.drawRoundRect(trackRect, trackH / 2f, trackH / 2f, trackActivePaint);

            float r = dragging ? thumbR * 1.07f : thumbR;
            canvas.drawCircle(thumbX, cy + dpF(getContext(), 1.5f), r, thumbShadowPaint);
            canvas.drawCircle(thumbX, cy, r, thumbPaint);
        }
    }

    /**
     * Crisp vector-drawn iOS Settings Squircle Icon Badge (like SF Symbols inside rounded squares).
     */
    public static final class IosIconBadge extends View {
        private final int iconType;
        private final int bgColor;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path path = new Path();

        public IosIconBadge(Context ctx, int iconType, int bgColor) {
            super(ctx);
            this.iconType = iconType;
            this.bgColor = bgColor;
            RgbLogoEffect.disableVivoNightMode(this);

            bgPaint.setColor(bgColor);
            bgPaint.setStyle(Paint.Style.FILL);

            strokePaint.setColor(Color.WHITE);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);

            fillPaint.setColor(Color.WHITE);
            fillPaint.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onDraw(Canvas c) {
            RgbLogoEffect.disableCanvasNightMode(c);
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;

            float r = w * 0.24f;
            rect.set(0f, 0f, w, h);
            c.drawRoundRect(rect, r, r, bgPaint);

            float cx = w * 0.5f;
            float cy = h * 0.5f;
            strokePaint.setStrokeWidth(Math.max(1.5f, w * 0.075f));

            switch (iconType) {
                case ICON_CHECK: {
                    path.reset();
                    path.moveTo(w * 0.27f, h * 0.52f);
                    path.lineTo(w * 0.44f, h * 0.68f);
                    path.lineTo(w * 0.74f, h * 0.34f);
                    c.drawPath(path, strokePaint);
                    break;
                }
                case ICON_ALERT: {
                    c.drawLine(cx, h * 0.26f, cx, h * 0.56f, strokePaint);
                    c.drawCircle(cx, h * 0.72f, w * 0.055f, fillPaint);
                    break;
                }
                case ICON_MEDIA: {
                    path.reset();
                    path.moveTo(w * 0.38f, h * 0.29f);
                    path.lineTo(w * 0.72f, cy);
                    path.lineTo(w * 0.38f, h * 0.71f);
                    path.close();
                    c.drawPath(path, fillPaint);
                    break;
                }
                case ICON_WALLPAPER: {
                    rect.set(w * 0.22f, h * 0.25f, w * 0.78f, h * 0.75f);
                    c.drawRoundRect(rect, w * 0.08f, w * 0.08f, strokePaint);
                    c.drawCircle(w * 0.37f, h * 0.40f, w * 0.055f, fillPaint);
                    path.reset();
                    path.moveTo(w * 0.27f, h * 0.69f);
                    path.lineTo(w * 0.47f, h * 0.50f);
                    path.lineTo(w * 0.59f, h * 0.61f);
                    path.lineTo(w * 0.73f, h * 0.46f);
                    c.drawPath(path, strokePaint);
                    break;
                }
                case ICON_SPARKLES: {
                    path.reset();
                    path.moveTo(cx, h * 0.20f);
                    path.quadTo(cx, cy, w * 0.80f, cy);
                    path.quadTo(cx, cy, cx, h * 0.80f);
                    path.quadTo(cx, cy, w * 0.20f, cy);
                    path.quadTo(cx, cy, cx, h * 0.20f);
                    path.close();
                    c.drawPath(path, fillPaint);
                    break;
                }
                case ICON_CPU: {
                    rect.set(w * 0.31f, h * 0.31f, w * 0.69f, h * 0.69f);
                    c.drawRoundRect(rect, w * 0.07f, w * 0.07f, strokePaint);
                    float[] pts = {0.42f, 0.58f};
                    for (float p : pts) {
                        c.drawLine(w * p, h * 0.19f, w * p, h * 0.29f, strokePaint);
                        c.drawLine(w * p, h * 0.71f, w * p, h * 0.81f, strokePaint);
                        c.drawLine(w * 0.19f, h * p, w * 0.29f, h * p, strokePaint);
                        c.drawLine(w * 0.71f, h * p, w * 0.81f, h * p, strokePaint);
                    }
                    break;
                }
                case ICON_PERSON: {
                    c.drawCircle(cx, h * 0.37f, w * 0.13f, fillPaint);
                    rect.set(w * 0.25f, h * 0.55f, w * 0.75f, h * 0.90f);
                    c.drawArc(rect, 180f, 180f, true, fillPaint);
                    break;
                }
                case ICON_BOOK: {
                    c.drawLine(w * 0.28f, h * 0.34f, w * 0.72f, h * 0.34f, strokePaint);
                    c.drawLine(w * 0.28f, h * 0.50f, w * 0.72f, h * 0.50f, strokePaint);
                    c.drawLine(w * 0.28f, h * 0.66f, w * 0.56f, h * 0.66f, strokePaint);
                    break;
                }
                case ICON_INFO: {
                    c.drawCircle(cx, h * 0.31f, w * 0.055f, fillPaint);
                    c.drawLine(cx, h * 0.45f, cx, h * 0.73f, strokePaint);
                    break;
                }
                case ICON_GLOBE: {
                    c.drawCircle(cx, cy, w * 0.27f, strokePaint);
                    c.drawLine(w * 0.23f, cy, w * 0.77f, cy, strokePaint);
                    rect.set(w * 0.38f, h * 0.23f, w * 0.62f, h * 0.77f);
                    c.drawOval(rect, strokePaint);
                    break;
                }
                case ICON_LAYER_BG: {
                    rect.set(w * 0.24f, h * 0.24f, w * 0.76f, h * 0.76f);
                    c.drawRoundRect(rect, w * 0.14f, w * 0.14f, fillPaint);
                    break;
                }
                case ICON_LAYER_BORDER: {
                    rect.set(w * 0.24f, h * 0.24f, w * 0.76f, h * 0.76f);
                    c.drawRoundRect(rect, w * 0.14f, w * 0.14f, strokePaint);
                    break;
                }
                case ICON_LAYER_TEXT: {
                    c.drawLine(w * 0.28f, h * 0.31f, w * 0.72f, h * 0.31f, strokePaint);
                    c.drawLine(cx, h * 0.31f, cx, h * 0.72f, strokePaint);
                    break;
                }
                case ICON_BATTERY: {
                    rect.set(w * 0.19f, h * 0.33f, w * 0.75f, h * 0.67f);
                    c.drawRoundRect(rect, w * 0.08f, w * 0.08f, strokePaint);
                    rect.set(w * 0.25f, h * 0.39f, w * 0.69f, h * 0.61f);
                    c.drawRoundRect(rect, w * 0.04f, w * 0.04f, fillPaint);
                    rect.set(w * 0.78f, h * 0.43f, w * 0.84f, h * 0.57f);
                    c.drawRoundRect(rect, w * 0.03f, w * 0.03f, fillPaint);
                    break;
                }
                default: {
                    c.drawCircle(cx, cy, w * 0.2f, fillPaint);
                    break;
                }
            }
        }
    }
}
