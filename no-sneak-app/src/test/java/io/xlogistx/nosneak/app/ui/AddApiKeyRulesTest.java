package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.app.NSAppUtil.AccountText;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The Add API key dialog's rule: no key is created without the API key itself. */
class AddApiKeyRulesTest {

    @Test
    void aKeyWithNoSecretIsRefused() {
        String noKey = AccountText.KEY_NO_KEY.getDisplayName();
        assertEquals(noKey, SubjectPanel.addKeyProblem("Claude", "", "", ""));
        assertEquals(noKey, SubjectPanel.addKeyProblem("Claude", "   ", "", ""));
        assertEquals(noKey, SubjectPanel.addKeyProblem("Claude", null, "", ""));
        assertEquals(noKey, SubjectPanel.addKeyProblem("", "", "", ""));
    }

    @Test
    void theLabelAndTheScopePairAreCheckedAfterTheKey() {
        assertEquals(AccountText.KEY_NO_LABEL.getDisplayName(), SubjectPanel.addKeyProblem(" ", "sk-1", "", ""));
        assertEquals(AccountText.KEY_SCOPE.getDisplayName(), SubjectPanel.addKeyProblem("Claude", "sk-1", "app", ""));
        assertNull(SubjectPanel.addKeyProblem("Claude", "sk-1", "", ""));
        assertNull(SubjectPanel.addKeyProblem("Claude", "sk-1", "app", "example.com"));
    }
}
