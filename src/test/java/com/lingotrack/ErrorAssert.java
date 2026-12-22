package com.lingotrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

public final class ErrorAssert {

    private ErrorAssert() {
    }

    /** The action must be refused because of exactly this rule. */
    public static void assertRule(BusinessError expected, ThrowingCallable action) {
        assertThatThrownBy(action)
                .isInstanceOfSatisfying(BusinessRuleException.class,
                        e -> assertThat(e.error()).isEqualTo(expected))
                .hasMessage(expected.message());
    }
}
