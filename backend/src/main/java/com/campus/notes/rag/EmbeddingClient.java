package com.campus.notes.rag;

import java.util.List;

public interface EmbeddingClient {

    List<float[]> embed(List<String> inputs);
}
