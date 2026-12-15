package com.photographynow.progress.application.port.in;

import com.photographynow.progress.application.MyProgress;
import java.util.UUID;

public interface GetMyProgressUseCase {

    MyProgress get(UUID userId);
}
