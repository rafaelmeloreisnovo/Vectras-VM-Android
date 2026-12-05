package com.vectras.vm.qemu;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class KvmProbeTest {

    @Test
    public void guestMatchesHost_rejectsCrossIsaAndUnknown() {
        assertTrue(KvmProbe.guestMatchesHost("arm64-v8a", "ARM64"));
        assertTrue(KvmProbe.guestMatchesHost("x86_64", "X86_64"));
        assertTrue(KvmProbe.guestMatchesHost("x86_64", "I386"));
        assertFalse(KvmProbe.guestMatchesHost("arm64-v8a", "I386"));
        assertFalse(KvmProbe.guestMatchesHost("x86_64", "ARM64"));
        assertFalse(KvmProbe.guestMatchesHost("x86_64", null));
        assertFalse(KvmProbe.guestMatchesHost(null, "I386"));
        assertFalse(KvmProbe.guestMatchesHost("arm64-v8a", "X86_64"));
        assertFalse(KvmProbe.guestMatchesHost("arm64-v8a", null));
        assertFalse(KvmProbe.guestMatchesHost("arm64-v8a", "PPC"));
    }

    @Test
    public void supportedAbi_allowsArm64AndX8664() {
        assertTrue(KvmProbe.isSupportedAbi("arm64-v8a"));
        assertTrue(KvmProbe.isSupportedAbi("x86_64"));
        assertTrue(KvmProbe.isSupportedAbi("riscv64"));
        assertFalse(KvmProbe.isSupportedAbi("armeabi-v7a"));
    }

    @Test
    public void hasKvmModule_detectsCoreAndVendorModules() {
        String modules = "kvm 123 0 - Live 0x0\n"
                + "kvm_intel 456 0 - Live 0x0\n";
        assertTrue(KvmProbe.hasKvmModule(modules));
        assertFalse(KvmProbe.hasKvmModule("binder 1 0 - Live 0x0\n"));
    }

    @Test
    public void supportsCpuVirtualization_detectsX86Flags() {
        assertTrue(KvmProbe.supportsCpuVirtualization("x86_64", "flags : fpu vmx aes"));
        assertTrue(KvmProbe.supportsCpuVirtualization("x86_64", "flags : fpu svm aes"));
        assertFalse(KvmProbe.supportsCpuVirtualization("x86_64", "flags : fpu aes"));
    }

    @Test
    public void supportsCpuVirtualization_detectsArm64Hints() {
        assertTrue(KvmProbe.supportsCpuVirtualization("arm64-v8a", "Features : fp asimd hypervisor"));
        assertTrue(KvmProbe.supportsCpuVirtualization("arm64-v8a", "Features : fp asimd hcr_el2"));
        assertTrue(KvmProbe.supportsCpuVirtualization("arm64-v8a", "Features : fp asimd kvm"));
        assertTrue(KvmProbe.supportsCpuVirtualization("arm64-v8a", "Features : fp asimd virt"));
        assertFalse(KvmProbe.supportsCpuVirtualization("arm64-v8a", "Features : fp asimd"));
    }

    @Test
    public void supportsCpuVirtualization_armVirtTokenDoesNotMatchVirtio() {
        String cpuInfo = "processor\t: 0\n"
                + "Features\t: fp asimd evtstrm virtio crc32\n";

        assertFalse(KvmProbe.supportsCpuVirtualization("arm64-v8a", cpuInfo));
    }

    @Test
    public void supportsCpuVirtualization_detectsRiscvHints() {
        assertTrue(KvmProbe.supportsCpuVirtualization("riscv64", "isa\t:\trv64imafdc h"));
        assertTrue(KvmProbe.supportsCpuVirtualization("riscv64", "features\t:\thypervisor"));
        assertFalse(KvmProbe.supportsCpuVirtualization("riscv64", "isa\t:\trv64imafdc"));
    }
    @Test
    public void supportsCpuVirtualization_riscvDoesNotAcceptNonVirtualizationTokens() {
        assertFalse(KvmProbe.supportsCpuVirtualization("riscv64", "isa	:	rv64imafdc zba zbb"));
        assertFalse(KvmProbe.supportsCpuVirtualization("riscv64", "features	:	sha2"));
    }

}
