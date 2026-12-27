package dev.nagramv.features.login;

import org.junit.Test;

import static org.junit.Assert.*;

public class TelegramApiTest {
    private static final String BUILT_IN = "a".repeat(32);
    private static final String CUSTOM = "B".repeat(32);

    @Test
    public void normalLoginIgnoresSavedFieldsUnlessExplicitlySelected() {
        TelegramApi api = TelegramApi.select(1, BUILT_IN, false, 2, CUSTOM);
        assertFalse(api.custom);
        assertEquals(1, api.id);
        assertEquals(BUILT_IN, api.hash);
    }

    @Test
    public void explicitChoiceSwitchesBothFieldsTogether() {
        TelegramApi api = TelegramApi.select(1, BUILT_IN, true, 2, CUSTOM);
        assertTrue(api.custom);
        assertEquals(2, api.id);
        assertEquals(CUSTOM, api.hash);
    }

    @Test
    public void incompletePreferencesFallBackToTheBuiltInPair() {
        for (TelegramApi api : new TelegramApi[] {
                TelegramApi.select(1, BUILT_IN, true, 0, CUSTOM),
                TelegramApi.select(1, BUILT_IN, true, 2, null),
                TelegramApi.select(1, BUILT_IN, true, 2, "a".repeat(31)),
                TelegramApi.select(1, BUILT_IN, true, 2, "z".repeat(32))}) {
            assertFalse(api.custom);
            assertEquals(1, api.id);
            assertEquals(BUILT_IN, api.hash);
        }
    }

    @Test
    public void acceptsOnlyPositiveIdsInTheProtocolRange() {
        assertEquals(123, TelegramApi.parseId("123"));
        assertEquals(Integer.MAX_VALUE, TelegramApi.parseId("2147483647"));
        for (String value : new String[] {"", "-2", "0", "a1", "2147483648", "9".repeat(20)}) {
            assertEquals(0, TelegramApi.parseId(value));
        }
    }
}
