package org.study.wschat.domain.port;

import java.util.List;
import org.study.wschat.domain.model.ChatMessage;
import org.study.wschat.domain.model.NewChatMessage;

public interface MessageRepository {

  ChatMessage save(NewChatMessage message);

  List<ChatMessage> findRecent(String room, int limit);
}
