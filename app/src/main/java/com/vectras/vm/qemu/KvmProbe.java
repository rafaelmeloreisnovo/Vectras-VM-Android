package com.vectras.vm.qemu;

import android.os.Build;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import java.io.FileDescriptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

public final class KvmProbe {

    private static final String KVM_DEVICE_PATH = "/dev/kvm";
    private static final String GZVM_DEVICE_PATH = "/dev/gzvm";
    private static final String KVM_SYS_MODULE_PATH = "/sys/module/kvm";
    private static final String PROC_MODULES_PATH = "/proc/modules";
    private static final String PROC_CPUINFO_PATH = "/proc/cpuinfo";
    private static final Pattern TOKEN_VIRT = Pattern.compile("\\bvirt\\b");
    private static final Pattern TOKEN_RISCV_VIRT = Pattern.compile("\\b(hypervisor|kvm|h)\\b");

    private KvmProbe() {
        throw new AssertionError("KvmProbe is a utility class and cannot be instantiated");
    }

    public static ProbeResult probe() {
        String abi = resolvePrimaryAbi();
        if (!isSupportedAbi(abi)) {
            return new ProbeResult(false, "unsupported host abi=" + abi);
        }

        // stat/open is evidence only for this caller, not QEMU or guest boot.
        String node = nodeState(KVM_DEVICE_PATH);
        if (!"CHAR_DEVICE".equals(node)) {
            return new ProbeResult(false, "KVM_" + node + "_GZVM_" + nodeState(GZVM_DEVICE_PATH));
        }
        FileDescriptor fd = null;
        try {
            fd = Os.open(KVM_DEVICE_PATH, OsConstants.O_RDWR | OsConstants.O_CLOEXEC, 0);
            return new ProbeResult(true, "KVM_OPEN_OK_API_UNTESTED");
        } catch (ErrnoException e) {
            return new ProbeResult(false, "KVM_" + errnoState(e.errno) + "_GZVM_" + nodeState(GZVM_DEVICE_PATH));
        } finally {
            if (fd != null) {
                try { Os.close(fd); } catch (ErrnoException ignored) { /* no promotion */ }
            }
        }
    }

    public static String describeInterfaces() {
        return "KVM=" + nodeState(KVM_DEVICE_PATH) + " | GZVM=" + nodeState(GZVM_DEVICE_PATH)
                + " | VM execution: NOT_TESTED";
    }

    private static String nodeState(String path) {
        try {
            return OsConstants.S_ISCHR(Os.stat(path).st_mode) ? "CHAR_DEVICE" : "NOT_CHAR_DEVICE";
        } catch (ErrnoException e) {
            return errnoState(e.errno);
        }
    }

    static String errnoState(int errno) {
        if (errno == OsConstants.EACCES || errno == OsConstants.EPERM) return "DENIED";
        if (errno == OsConstants.ENOENT || errno == OsConstants.ENOTDIR) return "NOT_FOUND";
        return "UNKNOWN_ERRNO_" + errno;
    }

    static boolean guestMatchesHost(String abi, String guest) {
        if (abi == null || guest == null) return false;
        return ("arm64-v8a".equals(abi) && "ARM64".equals(guest))
                || ("x86_64".equals(abi) && ("X86_64".equals(guest) || "I386".equals(guest)));
    }

    static ProbeResult forGuest(String guest) {
        if (!guestMatchesHost(resolvePrimaryAbi(), guest)) {
            return new ProbeResult(false, "HOST_GUEST_ARCH_MISMATCH_OR_UNKNOWN");
        }
        return probe();
    }

    static String resolvePrimaryAbi() {
        if (Build.SUPPORTED_ABIS == null || Build.SUPPORTED_ABIS.length == 0) {
            return "unknown";
        }
        return Build.SUPPORTED_ABIS[0];
    }

    static boolean isSupportedAbi(String abi) {
        if (abi == null) {
            return false;
        }
        String normalized = abi.toLowerCase(Locale.ROOT);
        return normalized.contains("arm64")
                || normalized.contains("x86_64")
                || normalized.contains("riscv64");
    }

    static boolean hasKvmModule(String modulesText) {
        if (modulesText == null || modulesText.isEmpty()) {
            return false;
        }
        String[] lines = modulesText.split("\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.startsWith("kvm ")
                    || trimmed.startsWith("kvm_intel ")
                    || trimmed.startsWith("kvm_amd ")
                    || trimmed.startsWith("kvm_arm ")
                    || trimmed.startsWith("kvm_arm64 ")) {
                return true;
            }
        }
        return false;
    }

    static boolean supportsCpuVirtualization(String abi, String cpuInfo) {
        if (cpuInfo == null || cpuInfo.isEmpty()) {
            return true;
        }
        String normalized = cpuInfo.toLowerCase(Locale.ROOT);
        if (abi != null && abi.toLowerCase(Locale.ROOT).contains("x86_64")) {
            return normalized.contains(" vmx") || normalized.contains(" svm");
        }
        if (abi != null && abi.toLowerCase(Locale.ROOT).contains("arm64")) {
            return normalized.contains(" hcr_el2")
                    || normalized.contains(" kvm")
                    || normalized.contains(" hypervisor")
                    || TOKEN_VIRT.matcher(normalized).find();
        }
        if (abi != null && abi.toLowerCase(Locale.ROOT).contains("riscv64")) {
            return TOKEN_RISCV_VIRT.matcher(normalized).find();
        }
        return false;
    }

    static String readTextFile(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }
        try {
            return new String(Files.readAllBytes(Path.of(path)), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            return "";
        }
    }

    public static final class ProbeResult {
        public final boolean enabled;
        public final String reason;

        private ProbeResult(boolean enabled, String reason) {
            this.enabled = enabled;
            this.reason = reason;
        }
    }
}
