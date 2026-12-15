package com.photographynow.chat.application;

import java.util.UUID;

/** Lo que el chat necesita saber de una persona para decidir si puede abrirse un chat con ella. */
public record ChatPerson(UUID id, boolean staff, boolean active) {
}
