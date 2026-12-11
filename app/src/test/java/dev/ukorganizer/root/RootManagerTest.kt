package dev.ukorganizer.root

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RootManagerTest {
    @Test fun uidZeroRequiresSuccessfulCommand() {
        val manager = RootManager(processFactory = { ProcessBuilder("sh", "-c", "printf 'uid=0(root) gid=0(root)'").start() })
        val result = manager.checkRoot()
        assertTrue(manager.isUidZero(result)); manager.close()
    }

    @Test fun nonZeroUidIsDenied() {
        val manager = RootManager(processFactory = { ProcessBuilder("sh", "-c", "printf 'uid=2000(shell)'").start() })
        val result = manager.checkRoot()
        assertFalse(manager.isUidZero(result)); manager.close()
    }
}
