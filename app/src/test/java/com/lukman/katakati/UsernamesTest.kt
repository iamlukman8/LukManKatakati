package com.lukman.katakati

import com.lukman.katakati.online.AccountError
import com.lukman.katakati.online.Usernames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsernamesTest {
    @Test
    fun usernamesAreLowerCaseWithoutAtOrSpaces() {
        assertEquals("rahim_01", Usernames.normalize("  @Rahim_01 "))
    }

    @Test
    fun validUsernames() {
        listOf("abc", "lukman", "rahim_01", "a2345678901234567890".take(20)).forEach {
            assertNull(it, Usernames.problem(it))
            assertTrue(Usernames.isValid(it))
        }
    }

    @Test
    fun invalidUsernamesExplainWhy() {
        assertEquals(AccountError.USERNAME_SHORT, Usernames.problem("ab"))
        assertEquals(AccountError.USERNAME_LONG, Usernames.problem("a".repeat(21)))
        assertEquals(AccountError.USERNAME_START, Usernames.problem("1abc"))
        assertEquals(AccountError.USERNAME_START, Usernames.problem("_abc"))
        assertEquals(AccountError.USERNAME_CHARS, Usernames.problem("ab-c"))
        assertEquals(AccountError.USERNAME_CHARS, Usernames.problem("ab.c"))
        assertEquals(AccountError.USERNAME_START, Usernames.problem("রহিম"))
        assertFalse(Usernames.isValid("ab c"))
    }

    @Test
    fun usernameMapsToAHiddenEmailAndBack() {
        val email = Usernames.emailFor("rahim_01")
        assertTrue(email.startsWith("rahim_01@"))
        assertEquals("rahim_01", Usernames.usernameFromEmail(email))
        assertNull(Usernames.usernameFromEmail("someone@gmail.com"))
        assertNull(Usernames.usernameFromEmail(null))
    }

    @Test
    fun searchUsesTheCleanPrefix() {
        assertEquals("rah", Usernames.searchPrefix(" @Rah "))
        assertNull(Usernames.searchPrefix("  "))
        assertNull(Usernames.searchPrefix("@"))
    }

    @Test
    fun displayNamesAreTrimmedAndShort() {
        assertEquals("লুকমান ভাই", Usernames.cleanDisplayName("  লুকমান   ভাই "))
        assertEquals(Usernames.MAX_DISPLAY_NAME, Usernames.cleanDisplayName("x".repeat(40)).length)
    }
}
