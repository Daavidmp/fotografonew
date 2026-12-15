package com.photographynow.chat.domain;

public enum ConversationKind {
    /** Se abre sola cuando un corrector acepta una corrección. */
    CORRECTION,
    /** La abre una persona cuando quiere, sin ninguna corrección de por medio. */
    DIRECT
}
