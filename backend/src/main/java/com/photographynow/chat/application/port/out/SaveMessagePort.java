package com.photographynow.chat.application.port.out;

import com.photographynow.chat.domain.Message;

public interface SaveMessagePort {

    Message save(Message message);
}
