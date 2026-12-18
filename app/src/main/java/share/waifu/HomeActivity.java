package share.waifu;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class HomeActivity extends Activity {
    private static final int ACCENT = 0xffc7adff;
    private static final int[][] POSITIONS = {
        {200, 393}, {343, 520}, {388, 660}, {349, 812},
        {752, 390}, {760, 552}, {716, 705}, {735, 858}
    };

    private record Sign(String label, boolean folder, String... packages) {}
    private record App(String label, ComponentName component) {}

    private static final Sign[][] SIGNS = {
        {
            new Sign("Telegram", false, "org.telegram.messenger", "org.telegram.messenger.web"),
            new Sign("Камера", false, "com.sec.android.app.camera", "com.android.camera2", "com.google.android.GoogleCamera"),
            new Sign("Маркеты", true, "ru.ozon.app.android", "com.wildberries.ru", "ru.yandex.market"),
            new Sign("Почта", true, "com.google.android.gm", "ru.mail.mailapp", "ru.yandex.mail"),
            new Sign("YouTube", false, "com.google.android.youtube"),
            new Sign("Банки", true, "ru.sberbankmobile", "ru.letobank.Prometheus"),
            new Sign("Игры", true),
            new Sign("Мессенджеры", true, "com.whatsapp", "org.thoughtcrime.securesms", "org.telegram.messenger"),
            new Sign("Табло района", false), new Sign("Часы", false)
        },
        {
            new Sign("Календарь", false, "com.samsung.android.calendar", "com.google.android.calendar", "com.android.calendar"),
            new Sign("Карты", true, "ru.yandex.yandexmaps", "com.google.android.apps.maps", "ru.dublgis.dgismobile"),
            new Sign("Транспорт", true, "ru.yandex.taxi", "ru.yandex.metro"),
            new Sign("Музыка", true, "ru.yandex.music", "com.spotify.music", "com.google.android.apps.youtube.music"),
            new Sign("Настройки", false, "com.android.settings"),
            new Sign("Книги", true, "ru.litres.android", "com.google.android.apps.books"),
            new Sign("Галерея", true, "com.sec.android.gallery3d", "com.google.android.apps.photos"),
            new Sign("Калькулятор", false, "com.sec.android.app.popupcalculator", "com.google.android.calculator", "com.android.calculator2"),
            new Sign("Табло района", false), new Sign("Часы", false)
        }
    };

    private SharedPreferences preferences;
    private District district;
    private int page;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        preferences = getSharedPreferences("launcher", MODE_PRIVATE);
        page = preferences.getInt("page", 0) == 1 ? 1 : 0;
        district = new District();
        setContentView(district);
        getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, this::showMenu);
    }

    private boolean isHome() {
        return getSystemService(RoleManager.class).isRoleHeld(RoleManager.ROLE_HOME);
    }

    private void openHomeSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (android.content.ActivityNotFoundException failure) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void showMenu() {
        boolean home = isHome();
        String[] actions = home
            ? new String[]{"Все приложения", "Сменить домашний экран", "Помощь с выходом"}
            : new String[]{"Все приложения", "Сделать домашним экраном", "Помощь с выходом", "Выйти из предпросмотра"};
        new AlertDialog.Builder(this).setTitle("WaifuShare").setItems(actions, (dialog, selected) -> {
            switch (selected) {
                case 0 -> chooseApp("Все приложения", this::launch);
                case 1 -> {
                    if (home) {
                        openHomeSettings();
                    } else {
                        RoleManager roles = getSystemService(RoleManager.class);
                        if (roles.isRoleAvailable(RoleManager.ROLE_HOME)) {
                            startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_HOME), 1);
                        } else {
                            openHomeSettings();
                        }
                    }
                }
                case 2 -> new AlertDialog.Builder(this)
                    .setTitle("Вернуться к One UI")
                    .setMessage("Открой системный выбор главного экрана и выбери «Главный экран One UI». В режиме предпросмотра достаточно нажать «Выйти из предпросмотра» или системную кнопку «Домой».")
                    .setPositiveButton("Открыть настройки", (d, w) -> openHomeSettings())
                    .setNegativeButton("Закрыть", null).show();
                case 3 -> finishAndRemoveTask();
            }
        }).show();
    }

    private void showSylvie() {
        new AlertDialog.Builder(this).setTitle("Сильви")
            .setMessage("Я здесь. В этой сборке чат пока не подключён.")
            .setPositiveButton("Закрыть", null).show();
    }

    private List<App> installedApps() {
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<App> apps = new ArrayList<>();
        for (ResolveInfo info : getPackageManager().queryIntentActivities(query, 0)) {
            String name = info.activityInfo.packageName;
            if (!name.equals(getPackageName())) {
                apps.add(new App(info.loadLabel(getPackageManager()).toString(),
                    new ComponentName(name, info.activityInfo.name)));
            }
        }
        apps.sort((left, right) -> left.label.compareToIgnoreCase(right.label));
        return apps;
    }

    private void launch(App app) {
        try {
            startActivity(Intent.makeMainActivity(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (android.content.ActivityNotFoundException | SecurityException failure) {
            Toast.makeText(this, "Не удалось открыть «" + app.label + "»", Toast.LENGTH_SHORT).show();
        }
    }

    private void chooseApp(String title, java.util.function.Consumer<App> onChoice) {
        List<App> apps = installedApps();
        if (apps.isEmpty()) {
            Toast.makeText(this, "Нет доступных приложений", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = apps.stream().map(App::label).toArray(String[]::new);
        new AlertDialog.Builder(this).setTitle(title).setItems(labels, (dialog, index) ->
            onChoice.accept(apps.get(index))).setNegativeButton("Закрыть", null).show();
    }

    private List<App> assigned(int index) {
        Sign sign = SIGNS[page][index];
        Set<String> saved = preferences.getStringSet(signKey(index), null);
        return installedApps().stream().filter(app -> saved != null
            ? saved.contains(app.component.flattenToString())
            : List.of(sign.packages).contains(app.component.getPackageName())).toList();
    }

    private String signKey(int index) {
        return "sign_" + page + "_" + index;
    }

    private boolean isFolder(int index) {
        return preferences.getBoolean(signKey(index) + "_folder", SIGNS[page][index].folder);
    }

    private boolean showsWidget(int index) {
        return index >= 8 && !preferences.contains(signKey(index));
    }

    private void openSign(int index) {
        Sign sign = SIGNS[page][index];
        if (showsWidget(index)) {
            editSign(index);
            return;
        }
        List<App> apps = assigned(index);
        if (!isFolder(index) && !apps.isEmpty()) {
            launch(apps.get(0));
            return;
        }
        if (apps.isEmpty()) {
            editSign(index);
            return;
        }
        new AlertDialog.Builder(this).setTitle(sign.label)
            .setItems(apps.stream().map(App::label).toArray(String[]::new), (dialog, position) -> launch(apps.get(position)))
            .setNeutralButton("Изменить", (dialog, position) -> editSign(index))
            .setNegativeButton("Закрыть", null).show();
    }

    private boolean editSign(int index) {
        Sign sign = SIGNS[page][index];
        String key = signKey(index);
        String[] modes = index >= 8
            ? new String[]{"Приложение", "Папка", "Вернуть виджет"}
            : new String[]{"Приложение", "Папка"};
        new AlertDialog.Builder(this).setTitle("Настроить · " + sign.label)
            .setItems(modes, (dialog, option) -> {
                if (option == 0) {
                    chooseApp("Выбрать приложение", app -> saveSign(key, false, Set.of(app.component.flattenToString())));
                } else if (option == 1) {
                    chooseFolderApps(index, key);
                } else {
                    preferences.edit().remove(key).remove(key + "_folder").remove(key + "_caption").apply();
                    district.updatePage();
                }
            }).setNegativeButton("Отмена", null).show();
        return true;
    }

    private void saveSign(String key, boolean folder, Set<String> selected) {
        String caption = folder ? "Папка · " + selected.size() :
            installedApps().stream().filter(app -> selected.contains(app.component.flattenToString()))
                .map(App::label).findFirst().orElse("Приложение");
        preferences.edit().putStringSet(key, selected).putBoolean(key + "_folder", folder)
            .putString(key + "_caption", caption).apply();
        district.updatePage();
    }

    private void chooseFolderApps(int index, String key) {
        if (installedApps().isEmpty()) {
            Toast.makeText(this, "Нет доступных приложений", Toast.LENGTH_SHORT).show();
            return;
        }
        List<App> apps = installedApps();
        Set<String> selection = new HashSet<>();
        for (App app : assigned(index)) selection.add(app.component.flattenToString());
        String[] labels = apps.stream().map(App::label).toArray(String[]::new);
        boolean[] checked = new boolean[apps.size()];
        for (int i = 0; i < apps.size(); i++) checked[i] = selection.contains(apps.get(i).component.flattenToString());
        new AlertDialog.Builder(this).setTitle("Приложения в папке").setMultiChoiceItems(labels, checked, (dialog, position, on) -> {
            String component = apps.get(position).component.flattenToString();
            if (on) selection.add(component);
            else selection.remove(component);
        }).setPositiveButton("Сохранить", (dialog, position) ->
            saveSign(key, true, selection))
            .setNegativeButton("Отмена", null).show();
    }

    private final class District extends FrameLayout {
        private final View[] signs = new View[10];
        private final TextView menu = chip("•••", "Меню и выход");
        private final TextView apps = chip("Приложения", "Все приложения");
        private final TextView previous = chip("❮", "Neon District");
        private final TextView next = chip("❯", "Район станции");
        private final View portrait = new View(HomeActivity.this);
        private final CityView scene = new CityView(HomeActivity.this, preferences, POSITIONS, page);
        private int insetTop, insetBottom, insetLeft, insetRight;
        private float startX, startY, origin;
        private android.animation.ValueAnimator glide;
        private boolean dragging;

        private void settle(int destination) {
            if (glide != null) glide.cancel();
            float start = scene.offset;
            page = destination;
            preferences.edit().putInt("page", page).apply();
            updatePage();
            glide = android.animation.ValueAnimator.ofFloat(start, destination);
            glide.setDuration(160 + (long)(260 * Math.abs(destination - start)));
            glide.setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f));
            glide.addUpdateListener(animation -> {
                scene.offset = (float) animation.getAnimatedValue();
                scene.invalidate();
            });
            glide.start();
        }
        private final int slop = ViewConfiguration.get(HomeActivity.this).getScaledTouchSlop();

        District() {
            super(HomeActivity.this);
            addView(scene);
            for (int i = 0; i < signs.length; i++) {
                final int index = i;
                View target = new View(HomeActivity.this);
                target.setFocusable(true);
                target.setOnClickListener(v -> openSign(index));
                target.setOnLongClickListener(v -> editSign(index));
                target.setDefaultFocusHighlightEnabled(true);
                addView(target);
                signs[i] = target;
            }
            portrait.setContentDescription("Сильви");
            portrait.setFocusable(true);
            portrait.setOnClickListener(v -> showSylvie());
            addView(portrait);
            addView(menu);
            addView(apps);
            addView(previous);
            addView(next);
            menu.setOnClickListener(v -> showMenu());
            apps.setOnClickListener(v -> chooseApp("Все приложения", HomeActivity.this::launch));
            previous.setOnClickListener(v -> settle(0));
            next.setOnClickListener(v -> settle(1));
            setOnApplyWindowInsetsListener((view, insets) -> {
                var bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                insetTop = bars.top;
                insetBottom = bars.bottom;
                insetLeft = bars.left;
                insetRight = bars.right;
                requestLayout();
                return insets;
            });
            updatePage();
        }

        TextView chip(String text, String description) {
            TextView view = new TextView(HomeActivity.this);
            view.setText(text);
            view.setTextColor(0xfff4efff);
            view.setTextSize(15);
            view.setGravity(Gravity.CENTER);
            view.setContentDescription(description);
            view.setFocusable(true);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(0xcf101126);
            shape.setCornerRadius(dp(14));
            shape.setStroke(dp(1), 0x997877ab);
            view.setBackground(shape);
            return view;
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                startX = event.getX();
                startY = event.getY();
                origin = scene.offset;
                dragging = glide != null && glide.isRunning();
                if (dragging) {
                    glide.cancel();
                    return true;
                }
            }
            if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
                float dx = Math.abs(event.getX() - startX);
                float dy = Math.abs(event.getY() - startY);
                dragging = dx > slop && dx > dy * 1.3f;
                return dragging;
            }
            return false;
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            float dx = event.getX() - startX;
            if (event.getActionMasked() == MotionEvent.ACTION_MOVE &&
                    Math.abs(dx) > Math.max(slop, Math.abs(event.getY() - startY))) dragging = true;
            if (dragging) {
                scene.offset = Math.max(0, Math.min(1, origin - dx / getWidth()));
                scene.invalidate();
                if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    boolean flick = Math.abs(dx) > dp(46) && event.getEventTime() - event.getDownTime() < 310;
                    settle(flick ? (dx < 0 ? 1 : 0) : Math.round(scene.offset));
                    dragging = false;
                } else if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    settle(page);
                    dragging = false;
                }
            }
            return true;
        }

        void updatePage() {
            for (int i = 0; i < signs.length; i++) {
                String caption = preferences.getString(signKey(i) + "_caption", "");
                signs[i].setContentDescription(caption.isEmpty() ? SIGNS[page][i].label : SIGNS[page][i].label + " · " + caption);
            }
            previous.setTextColor(page == 0 ? ACCENT : Color.WHITE);
            next.setTextColor(page == 1 ? ACCENT : Color.WHITE);
            previous.setSelected(page == 0);
            next.setSelected(page == 1);
            scene.refresh();
        }

        @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
            int w = right - left;
            int h = bottom - top;
            place(scene, 0, 0, w, h);
            scene.resize(w, h, insetTop, insetBottom);
            for (int i = 0; i < signs.length; i++) {
                RectF rect = scene.target(i, dp(46));
                place(signs[i], Math.round(rect.left), Math.round(rect.top),
                    Math.round(rect.width()), Math.round(rect.height()));
            }
            RectF sylvie = scene.portrait;
            place(portrait, (int)sylvie.left, (int)sylvie.top, (int)sylvie.width(), (int)sylvie.height());
            int barY = h - insetBottom - dp(49);
            int center = Math.min(w - insetRight - dp(104), Math.max((w + insetLeft - insetRight) / 2, (int)sylvie.right + dp(106)));
            place(menu, w - insetRight - dp(53), insetTop + dp(3), dp(48), dp(46));
            place(apps, center - dp(55), barY, dp(110), dp(45));
            place(previous, center - dp(103), barY, dp(44), dp(45));
            place(next, center + dp(59), barY, dp(44), dp(45));
        }

        void place(View view, int x, int y, int width, int height) {
            view.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
            view.layout(x, y, x + width, y + height);
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
