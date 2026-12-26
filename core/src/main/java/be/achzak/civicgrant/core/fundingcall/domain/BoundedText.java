package be.achzak.civicgrant.core.fundingcall.domain;

import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.error.BusinessRuleViolationException;
import be.achzak.civicgrant.core.common.domain.error.ErrorCode;

final class BoundedText {

    private BoundedText() {}

    static LocalizedText strip(LocalizedText text, int maxLength, ErrorCode tooLongCode) {
        LocalizedText stripped = new LocalizedText(text.nl().strip(), text.fr().strip());
        if (stripped.nl().length() > maxLength || stripped.fr().length() > maxLength) {
            throw new BusinessRuleViolationException(tooLongCode, "Text exceeds " + maxLength + " characters");
        }
        return stripped;
    }
}
