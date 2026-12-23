package app.morphe.extension.dcinsidecustom.settings;

import android.app.Activity;
import android.app.Application;
import android.app.Fragment;
import android.app.FragmentManager;
import android.content.res.Resources;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceManager;
import android.preference.PreferenceScreen;
import android.preference.SwitchPreference;
import android.view.View;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;

public final class CustomSettingsInjector implements Application.ActivityLifecycleCallbacks {
    private static final String SETTINGS_ACTIVITY_CLASS =
            "app.revanced.extension.dcinside.settings.SettingsActivity";
    private static final String FEATURES_SCREEN_KEY = "morphe_pref_category_features";
    private static final String FEATURES_TITLE_RESOURCE = "morphe_settings_section_features";
    private static final String FEATURES_ICON_RESOURCE = "morphe_pref_icon_features";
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

    private static final String HIDE_SPLIT_EMPTY_LOGO_TITLE_KO = "분할 모드 빈 화면 로고 숨기기";
    private static final String HIDE_SPLIT_EMPTY_LOGO_TITLE_EN = "Hide split mode empty logo";
    private static final String HIDE_SPLIT_EMPTY_LOGO_SUMMARY_KO =
            "분할 모드에서 선택된 글이 없을 때 표시되는 디시인사이드 로고를 숨깁니다.";
    private static final String HIDE_SPLIT_EMPTY_LOGO_SUMMARY_EN =
            "Hides the DCInside logo shown when no post is selected in split mode.";

    private static final String HIDE_GALLERY_LIST_TITLE_TITLE_KO = "글목록 상단 갤러리 이름 숨기기";
    private static final String HIDE_GALLERY_LIST_TITLE_TITLE_EN = "Hide gallery list title";
    private static final String HIDE_GALLERY_LIST_TITLE_SUMMARY_KO =
            "갤러리 글목록 화면 위쪽에 표시되는 갤러리 이름을 숨깁니다.";
    private static final String HIDE_GALLERY_LIST_TITLE_SUMMARY_EN =
            "Hides the gallery name shown at the top of the gallery post list screen.";

    private static final String HIDE_READ_TOP_TITLE_TITLE_KO = "게시글 상단 큰 제목 숨기기";
    private static final String HIDE_READ_TOP_TITLE_TITLE_EN = "Hide post top large title";
    private static final String HIDE_READ_TOP_TITLE_SUMMARY_KO =
            "글 내용 위에 표시되는 제목 중 맨 위 큰 제목을 숨깁니다.";
    private static final String HIDE_READ_TOP_TITLE_SUMMARY_EN =
            "Hides the larger top title shown above the post content.";

    private static final CustomSettingsInjector INSTANCE = new CustomSettingsInjector();

    private CustomSettingsInjector() {
    }

    public static CustomSettingsInjector getInstance() {
        return INSTANCE;
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
        tryInject(activity, 0);
    }

    @Override
    public void onActivityStarted(Activity activity) {
        tryInject(activity, 0);
    }

    @Override
    public void onActivityResumed(Activity activity) {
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
                fragment,
                featuresScreen,
                CustomSettings.KEY_WILDCARD_BLOCK,
                WILDCARD_BLOCK_TITLE_KO,
                WILDCARD_BLOCK_TITLE_EN,
                WILDCARD_BLOCK_SUMMARY_KO,
                WILDCARD_BLOCK_SUMMARY_EN
        );
        changed |= addToggle(
                activity,
                fragment,
                featuresScreen,
                CustomSettings.KEY_DISABLE_COMMENT_LIST_BLOCK,
                COMMENT_LIST_BLOCK_TITLE_KO,
                COMMENT_LIST_BLOCK_TITLE_EN,
                COMMENT_LIST_BLOCK_SUMMARY_KO,
                COMMENT_LIST_BLOCK_SUMMARY_EN
        );
        changed |= addToggle(
                activity,
                fragment,
                featuresScreen,
                CustomSettings.KEY_HIDE_SPLIT_EMPTY_LOGO,
                HIDE_SPLIT_EMPTY_LOGO_TITLE_KO,
                HIDE_SPLIT_EMPTY_LOGO_TITLE_EN,
                HIDE_SPLIT_EMPTY_LOGO_SUMMARY_KO,
                HIDE_SPLIT_EMPTY_LOGO_SUMMARY_EN
        );
        changed |= addToggle(
                activity,
                fragment,
                featuresScreen,
                CustomSettings.KEY_HIDE_GALLERY_LIST_TITLE,
                HIDE_GALLERY_LIST_TITLE_TITLE_KO,
                HIDE_GALLERY_LIST_TITLE_TITLE_EN,
                HIDE_GALLERY_LIST_TITLE_SUMMARY_KO,
                HIDE_GALLERY_LIST_TITLE_SUMMARY_EN
        );
        changed |= addToggle(
                activity,
                fragment,
                featuresScreen,
                CustomSettings.KEY_HIDE_READ_TOP_TITLE,
                HIDE_READ_TOP_TITLE_TITLE_KO,
                HIDE_READ_TOP_TITLE_TITLE_EN,
                HIDE_READ_TOP_TITLE_SUMMARY_KO,
                HIDE_READ_TOP_TITLE_SUMMARY_EN
        );

        if (changed) {
            applyPreferenceScreenToolbar(fragment, root);
        }
    }

    private static boolean addToggle(
            Activity activity,
            PreferenceFragment fragment,
            PreferenceScreen featuresScreen,
            String key,
            String titleKo,
            String titleEn,
            String summaryKo,
            String summaryEn
    ) {
        if (fragment.findPreference(key) != null || featuresScreen.findPreference(key) != null) {
            return false;
        }

        boolean korean = isKorean(activity);
        SwitchPreference preference = new SwitchPreference(activity);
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
