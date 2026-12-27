package tw.nekomimi.nekogram;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.PushListenerController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.LaunchActivity;

import java.util.Locale;

import dev.nagramv.features.login.TelegramApi;
import kotlin.Unit;
import tw.nekomimi.nekogram.helpers.AppRestartHelper;
import tw.nekomimi.nekogram.ui.BottomBuilder;
import tw.nekomimi.nekogram.utils.AndroidUtil;

public class NekoXConfig {

    public static final int TITLE_TYPE_TEXT = 0;
    public static final int TITLE_TYPE_ICON = 1;
    public static final int TITLE_TYPE_MIX = 2;

    private static final int API_TYPE_CUSTOM = 3;
    private static final SharedPreferences preferences =
            ApplicationLoader.applicationContext.getSharedPreferences("nekox_config", Context.MODE_PRIVATE);
    private static final TelegramApi api = TelegramApi.select(
            BuildConfig.APP_ID, BuildConfig.APP_HASH,
            preferences.getInt("custom_api", 0) == API_TYPE_CUSTOM,
            preferences.getInt("custom_app_id", 0),
            preferences.getString("custom_app_hash", ""));

    public static int currentAppId() {
        return api.id;
    }

    public static String currentAppHash() {
        return api.hash;
    }

    public static String formatLang(String name) {
        if (name == null || name.isEmpty()) {
            return getString(R.string.Default);
        } else {
            Locale locale = Locale.forLanguageTag(name.replace('_', '-'));
            return locale.getDisplayName(LocaleController.getInstance().currentLocale);
        }
    }

    public static int getNotificationColor() {
        int color = 0;
        Configuration configuration = ApplicationLoader.applicationContext.getResources().getConfiguration();
        boolean isDark = (configuration.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (isDark) {
            color = 0xffffffff;
        } else {
            if (Theme.getActiveTheme().hasAccentColors()) {
                color = Theme.getActiveTheme().getAccentColor(Theme.getActiveTheme().currentAccentId);
            }
            if (Theme.getActiveTheme().isDark() || color == 0) {
                color = Theme.getColor(Theme.key_actionBarDefault);
            }
            // too bright
            if (AndroidUtilities.computePerceivedBrightness(color) >= 0.721f) {
                color = Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader) | 0xff000000;
            }
        }
        return color;
    }

    public static void showCustomApiBottomSheet(BaseFragment fragment) {
        final Context context = fragment.getContext();
        if (context == null) return;

        BottomBuilder builder = new BottomBuilder(context);
        builder.addTitle(getString(R.string.CustomApi), true, getString(R.string.UseCustomApiNotice));

        EditText[] inputs = new EditText[2];
        builder.addRadioItem(getString(R.string.CustomApiNo), !api.custom, cell -> {
            builder.doRadioCheck(cell);
            for (EditText input : inputs) input.setVisibility(View.GONE);
            return Unit.INSTANCE;
        });
        var custom = builder.addRadioItem(getString(R.string.CustomApiInput), api.custom, cell -> {
            builder.doRadioCheck(cell);
            for (EditText input : inputs) input.setVisibility(View.VISIBLE);
            return Unit.INSTANCE;
        });

        inputs[0] = builder.addEditText("api_id");
        inputs[0].setInputType(InputType.TYPE_CLASS_NUMBER);
        inputs[1] = builder.addEditText("api_hash");
        inputs[1].setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        if (api.custom) {
            inputs[0].setText(String.valueOf(api.id));
            inputs[1].setText(api.hash);
        } else {
            for (EditText input : inputs) input.setVisibility(View.GONE);
        }

        builder.addCancelButton();
        builder.addButton(getString(R.string.Set), true, it -> {
            boolean useCustom = custom.isChecked();
            SharedPreferences.Editor editor = preferences.edit();
            if (useCustom) {
                int id = TelegramApi.parseId(inputs[0].getText().toString().trim());
                String hash = inputs[1].getText().toString().trim();
                if (id == 0) {
                    AndroidUtil.showInputError(inputs[0]);
                    return Unit.INSTANCE;
                }
                if (!TelegramApi.validHash(hash)) {
                    AndroidUtil.showInputError(inputs[1]);
                    return Unit.INSTANCE;
                }
                if (api.custom && api.id == id && api.hash.equals(hash)) {
                    builder.dismiss();
                    return Unit.INSTANCE;
                }
                editor.putInt("custom_api", API_TYPE_CUSTOM)
                        .putInt("custom_app_id", id)
                        .putString("custom_app_hash", hash);
            } else {
                if (!api.custom) {
                    builder.dismiss();
                    return Unit.INSTANCE;
                }
                editor.remove("custom_api").remove("custom_app_id").remove("custom_app_hash");
            }

            editor.apply();
            if (BuildConfig.HAS_FIREBASE && useCustom != api.custom) {
                AndroidUtil.setPushService(!useCustom);
                PushListenerController.reconcilePushRegistration();
            }
            builder.dismiss();
            showRestartDialog(context);
            return Unit.INSTANCE;
        });
        builder.show();
    }

    private static void showRestartDialog(Context context) {
        AlertDialog restart = new AlertDialog(context, 0);
        restart.setTitle(getString(R.string.NagramX));
        restart.setMessage(getString(R.string.RestartAppToTakeEffect));
        restart.setPositiveButton(getString(R.string.OK), (__, ___) ->
                AppRestartHelper.triggerRebirth(context, new Intent(context, LaunchActivity.class)));
        restart.setCancelable(false);
        restart.show();
    }

}
