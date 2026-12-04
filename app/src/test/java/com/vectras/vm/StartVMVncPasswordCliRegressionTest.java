package com.vectras.vm;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;

import android.app.Activity;

import java.io.File;
import java.io.IOException;

import com.vectras.qemu.MainSettingsManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockedStatic;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class StartVMVncPasswordCliRegressionTest {

    @Test
    public void env_withExternalVncPassword_doesNotExposePasswordInCliArgs() throws IOException {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        // Synthetic resolver fixture only; StartVM.env builds arguments, never runs it.
        File binDir = new File(activity.getFilesDir(), "distro/usr/bin");
        assertTrue(binDir.isDirectory() || binDir.mkdirs());
        File binary = new File(binDir, "qemu-system-x86_64");
        assertTrue(binary.createNewFile());
        assertTrue(binary.setExecutable(true, true));
        StartVM.cdrompath = null;

        String vncPassword = "My\"Secret\\Pass";

        try (MockedStatic<MainSettingsManager> settings = mockStatic(MainSettingsManager.class)) {
            settings.when(() -> MainSettingsManager.getArch(any(Activity.class))).thenReturn("X86_64");
            settings.when(() -> MainSettingsManager.getIfType(any(Activity.class))).thenReturn("");
            settings.when(() -> MainSettingsManager.get3dfxEnabled(any(Activity.class))).thenReturn(false);
            settings.when(() -> MainSettingsManager.getVmUi(any(Activity.class))).thenReturn("VNC");
            settings.when(() -> MainSettingsManager.getUseSdl(any(Activity.class))).thenReturn(false);
            settings.when(() -> MainSettingsManager.getSharedFolder(any(Activity.class))).thenReturn(false);
            settings.when(() -> MainSettingsManager.getBoot(any(Activity.class))).thenReturn("c");
            settings.when(() -> MainSettingsManager.useDefaultBios(any(Activity.class))).thenReturn(false);
            settings.when(() -> MainSettingsManager.getuseUEFI(any(Activity.class))).thenReturn(false);
            settings.when(() -> MainSettingsManager.useMemoryOvercommit(any(Activity.class))).thenReturn(false);
            settings.when(() -> MainSettingsManager.useLocalTime(any(Activity.class))).thenReturn(false);
            settings.when(() -> MainSettingsManager.getVncExternalPassword(any(Activity.class))).thenReturn(vncPassword);
            settings.when(() -> MainSettingsManager.getVncExternal(any(Activity.class))).thenReturn(true);
            settings.when(() -> MainSettingsManager.getRunQemuWithXterm(any(Activity.class))).thenReturn(false);

            String env = StartVM.env(activity, "-nodefaults", "", false);

            assertTrue(env.contains(",password=on"));
            assertFalse(env.contains(vncPassword));
            assertFalse(env.contains("password-secret=vncpass"));
            assertFalse(env.contains("-object secret,id=vncpass"));
            assertFalse(env.contains("-object  secret,id=vncpass"));
        }
    }
}
