package com.splitcheck.app.domain.model

sealed interface SplitError {
    data object NoParticipants : SplitError
    data object DuplicateParticipants : SplitError
    data object NonPositiveTotal : SplitError
    data object TooManyDecimals : SplitError
    data object SharesNotEqualTotal : SplitError
    data object PercentNot100 : SplitError
    data object NegativeValue : SplitError
    data object ZeroParts : SplitError
}

class SplitException(val error: SplitError) : IllegalArgumentException(error.toString())
