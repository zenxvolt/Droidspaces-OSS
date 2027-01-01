package com.droidspaces.app.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import com.droidspaces.app.R
import com.droidspaces.app.ui.theme.DsIcons

object IconUtils {

    // Returns drawable res ID for a distro name, or null for the DsIcons.Logo fallback.
    // Safe to call from any thread, no Compose context needed.
    fun getDistroIconRes(name: String?): Int? {
        val s = name ?: return null
        return when {
            s.contains("Ubuntu", true) -> R.drawable.ic_ubuntu
            s.contains("Debian", true) -> R.drawable.ic_debian
            s.contains("Alpine", true) -> R.drawable.ic_alpine
            s.contains("Artix", true) -> R.drawable.ic_artix
            (s.contains("Arch-", true) || s.contains("Arch_", true) || s.contains("Arch ", true) || s.equals("Arch", true)) -> R.drawable.ic_arch
            s.contains("Fedora", true) -> R.drawable.ic_fedora
            s.contains("NixOS", true) -> R.drawable.ic_nixos
            s.contains("OpenWrt", true) -> R.drawable.ic_openwrt
            s.contains("Gentoo", true) -> R.drawable.ic_gentoo
            s.contains("Devuan", true) -> R.drawable.ic_devuan
            s.contains("Kali", true) -> R.drawable.ic_kali
            s.contains("Suse", true) -> R.drawable.ic_suse
            s.contains("CentOS", true) -> R.drawable.ic_centos
            s.contains("Rocky", true) -> R.drawable.ic_rocky
            s.contains("Alma", true) -> R.drawable.ic_almalinux
            s.contains("Red", true) || s.contains("RHEL", true) -> R.drawable.ic_redhat
            s.contains("Void", true) -> R.drawable.ic_void
            s.contains("Manjaro", true) -> R.drawable.ic_manjaro
            s.contains("SteamOS", true) -> R.drawable.ic_steamos
            s.contains("Raspberry", true) || s.contains("Raspbian", true) -> R.drawable.ic_raspberry
            s.contains("BusyBox", true) -> R.drawable.ic_busybox
            s.contains("FreeBSD", true) -> R.drawable.ic_freebsd
            s.contains("Slackware", true) -> R.drawable.ic_slackware
            s.contains("Mint", true) -> R.drawable.ic_mint
            s.contains("Azure", true) || s.contains("Mariner", true) -> R.drawable.ic_azure
            else -> null
        }
    }

    /** The colour people know a distro by, for its tile. Null for one that has none of its own. */
    fun getDistroColor(name: String?): Color? = when (getDistroIconRes(name)) {
        R.drawable.ic_ubuntu -> 0xFFE95420
        R.drawable.ic_debian, R.drawable.ic_devuan -> 0xFFD70A53
        R.drawable.ic_alpine -> 0xFF1E8CB8
        R.drawable.ic_arch, R.drawable.ic_artix -> 0xFF1793D1
        R.drawable.ic_fedora -> 0xFF3C6EB4
        R.drawable.ic_nixos -> 0xFF5277C3
        R.drawable.ic_openwrt -> 0xFF00A0BE
        R.drawable.ic_gentoo -> 0xFF8A7FD0
        R.drawable.ic_kali -> 0xFF367BF0
        R.drawable.ic_suse -> 0xFF73BA25
        R.drawable.ic_centos -> 0xFF9A4FA0
        R.drawable.ic_rocky -> 0xFF10B981
        R.drawable.ic_almalinux -> 0xFFE0A100
        R.drawable.ic_redhat -> 0xFFEE0000
        R.drawable.ic_void -> 0xFF478061
        R.drawable.ic_manjaro -> 0xFF35BFA4
        R.drawable.ic_steamos -> 0xFF4A7FD6
        R.drawable.ic_raspberry -> 0xFFC51A4A
        R.drawable.ic_freebsd -> 0xFFD0342C
        R.drawable.ic_mint -> 0xFF69B53F
        R.drawable.ic_azure -> 0xFF0078D4
        else -> null
    }?.let { Color(it) }

    // Names a distro goes by in a file name
    private val distros = listOf(
        "Ubuntu", "Debian", "Alpine", "Artix", "Arch", "Fedora", "NixOS", "OpenWrt", "Gentoo", "Devuan", "Kali", "openSUSE",
        "SUSE", "CentOS", "Rocky", "Alma", "RedHat", "RHEL", "Void", "Manjaro", "SteamOS", "Raspberry", "Raspbian",
        "BusyBox", "FreeBSD", "Slackware", "Mint", "Azure", "Mariner"
    )

    /**
     * The distro a file name speaks of, or null: "Arch" for archlinux-2026.tar.gz. Only as a word
     * of its own, because [getDistroIconRes] would find Red Hat in "restored.tar.gz".
     */
    fun distroInFileName(name: String): String? = distros.firstOrNull {
        Regex("(?<![a-z])(linux)?$it(linux)?(os|arm)?(?![a-z])", RegexOption.IGNORE_CASE).containsMatchIn(name)
    }

    @Composable
    fun getDistroIcon(name: String?): Painter {
        val res = getDistroIconRes(name)
        return if (res != null) painterResource(id = res)
        else rememberVectorPainter(image = DsIcons.Logo)
    }
}
