package com.webstan.evdetasarruf;

import com.google.ai.edge.litertlm.*;
import java.io.File;
import java.util.Collections;

/** Kept in a separate Android process so a native GPU failure does not kill the watchlist. */
final class LocalVision {
    static String run(File model,File image,File cache,boolean gpu) {
        if(!cache.isDirectory()&&!cache.mkdirs())throw new IllegalStateException("Model önbelleği oluşturulamadı");
        Backend backend=gpu?new Backend.GPU():new Backend.CPU(4);
        Engine engine=new Engine(new EngineConfig(model.getAbsolutePath(),backend,backend,null,1024,1,cache.getAbsolutePath()));
        try {
            engine.initialize();
            ConversationConfig conf=new ConversationConfig(null,Collections.emptyList(),Collections.emptyList(),new SamplerConfig(16,0.9,0.1,0),false);
            try(Conversation conversation=engine.createConversation(conf)){
                Contents content=Contents.Companion.of(new Content.ImageFile(image.getAbsolutePath()),new Content.Text(AiSuggestions.PROMPT));
                return conversation.sendMessage(content,Collections.emptyMap()).toString();
            }
        } finally {if(engine.isInitialized())engine.close();}
    }
}
