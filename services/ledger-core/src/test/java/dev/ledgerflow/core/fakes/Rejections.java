package dev.ledgerflow.core.fakes;

import static org.assertj.core.api.Assertions.catchThrowableOfType;

import dev.ledgerflow.core.shared.domain.ValidationException;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

public final class Rejections {

    private Rejections() {
    }

    /** Messages by field of the validation error the call must end with. */
    public static Map<String, List<String>> rejected(ThrowingCallable call) {
        ValidationException e = catchThrowableOfType(ValidationException.class, call);
        if (e == null) {
            throw new AssertionError("Expected the submission to be rejected");
        }
        return e.fields();
    }
}
