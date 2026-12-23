package app.morphe.extension.dcinsidecustom.settings;

import android.app.Activity;
import android.app.Application;
import android.app.Fragment;
import android.app.FragmentManager;
import android.content.Context;
import android.content.res.Resources;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceGroup;
import android.preference.PreferenceManager;
import android.preference.PreferenceScreen;
import android.preference.SwitchPreference;
import android.view.View;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;

import app.morphe.extension.dcinsidecustom.splash.SplashIconHider;

public final class CustomSettingsInjector implements Application.ActivityLifecycleCallbacks {
    private static final String SETTINGS_ACTIVITY_CLASS =
            "app.revanced.extension.dcinside.settings.SettingsActivity";
    private static final String FEATURES_SCREEN_KEY = "morphe_pref_category_features";
    private static final String FEATURES_TITLE_RESOURCE = "morphe_settings_section_features";
    private static final String FEATURES_ICON_RESOURCE = "morphe_pref_icon_features";
    private static final String MORPHE_SWITCH_PREFERENCE_CLASS =
            "app.morphe.extension.shared.settings.preference.MorpheSwitchPreference";
    private static final int SETTINGS_FRAGMENT_CONTAINER_ID = 0x00f00001;
    private static final long RETRY_DELAY_MS = 32L;
    private static final int MAX_RETRY_ATTEMPTS = 25;

    private static final String WILDCARD_BLOCK_TITLE_KO = "와일드카드 차단";
    private static final String WILDCARD_BLOCK_TITLE_EN = "Enable wildcard block";
    private static final String WILDCARD_BLOCK_SUMMARY_KO =
            "게시글 제목과 닉네임 차단에서 *, ? 와일드카드를 지원합니다.";
    private static final String WILDCARD_BLOCK_SUMMARY_EN =
            "Adds *, ? wildcard matching for post titles and nicknames.";

    private static final String COMMENT_LIST_BLOCK_TITLE_KO = "댓글 차단 비활성화";
    private static final String COMMENT_LIST_BLOCK_TITLE_EN = "Disable comment list block";
    private static final String COMMENT_LIST_BLOCK_SUMMARY_KO =
            "댓글 목록과 댓글 알림에서 차단 필터를 적용하지 않습니다.";
    private static final String COMMENT_LIST_BLOCK_SUMMARY_EN =
            "Disables block filtering in comment lists and comment notifications.";

    private static final String HIDE_DCINSIDE_UI_TITLE_KO = "디시 숨기기";
    private static final String HIDE_DCINSIDE_UI_TITLE_EN = "Hide DCInside UI";
    private static final String HIDE_DCINSIDE_UI_SUMMARY_KO =
            "시작 화면 아이콘, 메인 상단 dcinside.com 로고, 분할 모드 빈 화면 로고, " +
                    "글목록 갤러리 이름, 게시글 상단 큰 제목을 숨기고 " +
                    "자동새로고침 버튼을 메뉴 옆으로 이동합니다.";
    private static final String HIDE_DCINSIDE_UI_SUMMARY_EN =
            "Hides the startup splash icon, main top dcinside.com logo, split-mode empty logo, " +
                    "gallery list title, and post top large title, and moves the auto-refresh " +
                    "button next to the menu button.";

    private static final CustomSettingsInjector INSTANCE = new CustomSettingsInjector();

    private CustomSettingsInjector() {
    }

    public static CustomSettingsInjector getInstance() {
        return INSTANCE;
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
        SplashIconHider.onActivityCreated(activity);
        tryInject(activity, 0);
    }

    @Override
    public void onActivityStarted(Activity activity) {
        SplashIconHider.onActivityStarted(activity);
        tryInject(activity, 0);
    }

    @Override
    public void onActivityResumed(Activity activity) {
        SplashIconHider.onActivityResumed(activity);
        tryInject(activity, 0);
    }

    @Override
    public void onActivityPaused(Activity activity) {
    }

    @Override
    public void onActivityStopped(Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
        SplashIconHider.onActivityDestroyed(activity);
    }

    private static void tryInject(Activity activity, int attempt) {
        if (activity == null) {
            return;
        }

        if (!SETTINGS_ACTIVITY_CLASS.equals(activity.getClass().getName())) {
            return;
        }

        try {
            PreferenceFragment fragment = findSettingsFragment(activity);
            if (fragment == null || fragment.getPreferenceScreen() == null) {
                scheduleRetry(activity, attempt);
                return;
            }

            injectPreferences(activity, fragment);
        } catch (Throwable ignored) {
        }
    }

    private static void scheduleRetry(Activity activity, int attempt) {
        if (attempt >= MAX_RETRY_ATTEMPTS) {
            return;
        }

        try {
            View decorView = activity.getWindow() != null
                    ? activity.getWindow().getDecorView()
                    : null;
            if (decorView == null) {
                return;
            }

            decorView.postDelayed(() -> tryInject(activity, attempt + 1), RETRY_DELAY_MS);
        } catch (Throwable ignored) {
        }
    }

    private static PreferenceFragment findSettingsFragment(Activity activity) {
        try {
            FragmentManager fragmentManager = activity.getFragmentManager();
            Fragment fragment = fragmentManager.findFragmentById(SETTINGS_FRAGMENT_CONTAINER_ID);
            if (fragment instanceof PreferenceFragment) {
                return (PreferenceFragment) fragment;
            }

            List<Fragment> fragments = fragmentManager.getFragments();
            if (fragments != null) {
                for (Fragment candidate : fragments) {
                    if (candidate instanceof PreferenceFragment) {
                        return (PreferenceFragment) candidate;
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        return null;
    }

    private static void injectPreferences(Activity activity, PreferenceFragment fragment) {
        PreferenceScreen root = fragment.getPreferenceScreen();
        if (root == null) {
            return;
        }

        Preference existing = fragment.findPreference(FEATURES_SCREEN_KEY);
        if (existing == null) {
            existing = root.findPreference(FEATURES_SCREEN_KEY);
        }

        PreferenceScreen featuresScreen;
        if (existing instanceof PreferenceScreen) {
            featuresScreen = (PreferenceScreen) existing;
        } else {
            PreferenceManager preferenceManager = fragment.getPreferenceManager();
            if (preferenceManager == null) {
                return;
            }

            featuresScreen = preferenceManager.createPreferenceScreen(activity);
            if (featuresScreen == null) {
                return;
            }

            featuresScreen.setKey(FEATURES_SCREEN_KEY);
            featuresScreen.setTitle(resolveFeaturesTitle(activity));
            try {
                int iconId = activity.getResources().getIdentifier(
                        FEATURES_ICON_RESOURCE,
                        "drawable",
                        activity.getPackageName()
                );
                if (iconId != 0) {
                    featuresScreen.setIcon(iconId);
                }
            } catch (Throwable ignored) {
            }

            root.addPreference(featuresScreen);
        }

        boolean changed = false;
        changed |= addToggle(
                activity,
                root,
                featuresScreen,
                CustomSettings.KEY_WILDCARD_BLOCK,
                WILDCARD_BLOCK_TITLE_KO,
                WILDCARD_BLOCK_TITLE_EN,
                WILDCARD_BLOCK_SUMMARY_KO,
                WILDCARD_BLOCK_SUMMARY_EN
        );
        changed |= addToggle(
                activity,
                root,
                featuresScreen,
                CustomSettings.KEY_DISABLE_COMMENT_LIST_BLOCK,
                COMMENT_LIST_BLOCK_TITLE_KO,
                COMMENT_LIST_BLOCK_TITLE_EN,
                COMMENT_LIST_BLOCK_SUMMARY_KO,
                COMMENT_LIST_BLOCK_SUMMARY_EN
        );
        changed |= addToggle(
                activity,
                root,
                featuresScreen,
                CustomSettings.KEY_HIDE_DCINSIDE_UI,
                HIDE_DCINSIDE_UI_TITLE_KO,
                HIDE_DCINSIDE_UI_TITLE_EN,
                HIDE_DCINSIDE_UI_SUMMARY_KO,
                HIDE_DCINSIDE_UI_SUMMARY_EN
        );

        if (changed) {
            applyPreferenceScreenToolbar(fragment, root);
        }
    }

    private static boolean addToggle(
            Activity activity,
            PreferenceScreen root,
            PreferenceScreen featuresScreen,
            String key,
            String titleKo,
            String titleEn,
            String summaryKo,
            String summaryEn
    ) {
        if (root.findPreference(key) != null || featuresScreen.findPreference(key) != null) {
            return false;
        }

        boolean korean = isKorean(activity);
        SwitchPreference preference = createMatchingSwitchPreference(activity, root);
        preference.setKey(key);
        preference.setPersistent(false);
        preference.setTitle(korean ? titleKo : titleEn);
        preference.setSummary(korean ? summaryKo : summaryEn);
        preference.setChecked(CustomSettings.getBoolean(key));
        preference.setOnPreferenceChangeListener((pref, newValue) -> {
            if (!(newValue instanceof Boolean)) {
                return false;
            }

            CustomSettings.setBoolean(key, (Boolean) newValue);
            return true;
        });

        featuresScreen.addPreference(preference);
        return true;
    }

    /**
     * Creates the same switch preference implementation used by Ample's own settings rows.
     *
     * <p>Ample's settings XML maps {@code SwitchPreference} entries to
     * {@code MorpheSwitchPreference}, which draws the custom row and switch via
     * {@code MorphePreferenceStyle}. The class lives in the shared Morphe extension bundled with
     * the patched app, so it is resolved reflectively: first from an existing switch preference
     * in the settings screen, then by class name. Falls back to the platform switch preference
     * when the Morphe implementation is unavailable.
     */
    private static SwitchPreference createMatchingSwitchPreference(
            Activity activity,
            PreferenceGroup root
    ) {
        Class<?> switchClass = findMorpheSwitchClass(root);
        if (switchClass == null) {
            try {
                Class<?> candidate = Class.forName(MORPHE_SWITCH_PREFERENCE_CLASS);
                if (SwitchPreference.class.isAssignableFrom(candidate)) {
                    switchClass = candidate;
                }
            } catch (Throwable ignored) {
            }
        }

        if (switchClass != null) {
            try {
                Constructor<?> constructor = switchClass.getConstructor(Context.class);
                Object instance = constructor.newInstance(activity);
                if (instance instanceof SwitchPreference) {
                    return (SwitchPreference) instance;
                }
            } catch (Throwable ignored) {
            }
        }

        return new SwitchPreference(activity);
    }

    private static Class<?> findMorpheSwitchClass(PreferenceGroup group) {
        if (group == null) {
            return null;
        }

        Class<?> fallback = null;
        try {
            for (int i = 0, count = group.getPreferenceCount(); i < count; i++) {
                Preference preference = group.getPreference(i);
                if (preference == null) {
                    continue;
                }

                if (preference instanceof SwitchPreference) {
                    Class<?> candidate = preference.getClass();
                    if (candidate != SwitchPreference.class) {
                        if (candidate.getName().contains("MorpheSwitchPreference")) {
                            return candidate;
                        }
                        if (fallback == null) {
                            fallback = candidate;
                        }
                    }
                }

                if (preference instanceof PreferenceGroup) {
                    Class<?> nested = findMorpheSwitchClass((PreferenceGroup) preference);
                    if (nested != null) {
                        if (nested.getName().contains("MorpheSwitchPreference")) {
                            return nested;
                        }
                        if (fallback == null) {
                            fallback = nested;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        return fallback;
    }

    private static CharSequence resolveFeaturesTitle(Activity activity) {
        try {
            Resources resources = activity.getResources();
            int resourceId = resources.getIdentifier(
                    FEATURES_TITLE_RESOURCE,
                    "string",
                    activity.getPackageName()
            );
            if (resourceId != 0) {
                CharSequence title = resources.getText(resourceId);
                if (title != null && title.length() > 0) {
                    return title;
                }
            }
        } catch (Throwable ignored) {
        }

        return isKorean(activity) ? "기능" : "Features";
    }

    private static boolean isKorean(Activity activity) {
        try {
            Locale locale = activity.getResources()
                    .getConfiguration()
                    .getLocales()
                    .get(0);
            if (locale != null) {
                return locale.getLanguage().startsWith("ko");
            }
        } catch (Throwable ignored) {
        }

        return Locale.getDefault().getLanguage().startsWith("ko");
    }

    private static void applyPreferenceScreenToolbar(
            PreferenceFragment fragment,
            PreferenceScreen root
    ) {
        try {
            Class<?> type = fragment.getClass();
            while (type != null) {
                try {
                    Method method = type.getDeclaredMethod(
                            "setPreferenceScreenToolbar",
                            PreferenceScreen.class
                    );
                    method.setAccessible(true);
                    method.invoke(fragment, root);
                    return;
                } catch (NoSuchMethodException ignored) {
                    type = type.getSuperclass();
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
