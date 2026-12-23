package io.github.tutushubham.testing

import io.github.tutushubham.device.SystemScreen
import io.github.tutushubham.device.SystemScreens

/** A [SystemScreens] with only the [available] screens; [opened] records what was opened. */
public class FakeSystemScreens(
    private val available: Set<SystemScreen> = SystemScreen.entries.toSet(),
) : SystemScreens {
    public val opened: MutableList<SystemScreen> = mutableListOf()

    override fun open(screen: SystemScreen): Boolean = (screen in available).also { if (it) opened += screen }
}
