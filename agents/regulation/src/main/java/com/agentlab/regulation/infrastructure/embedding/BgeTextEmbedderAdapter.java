package com.agentlab.regulation.infrastructure.embedding;

import com.agentlab.regulation.domain.search.Embedding;
import com.agentlab.regulation.domain.search.TextEmbedder;

import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.onnx.bgesmallenv15q.BgeSmallEnV15QuantizedEmbeddingModel;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.SequenceInputStream;
import java.io.UncheckedIOException;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import jakarta.annotation.PreDestroy;

import org.springframework.stereotype.Component;

@Component
class BgeTextEmbedderAdapter implements TextEmbedder {

  private static final String SEARCH_PREFIX =
      "Represent this sentence for searching relevant passages: ";
  private static final int MAX_TOKENS = 512;
  private static final String MODEL_FILE = "/bge-small-en-v1.5-q.onnx";
  private static final String TOKENIZER_FILE = "/bge-small-en-v1.5-q-tokenizer.json";

  private final BgeSmallEnV15QuantizedEmbeddingModel model;
  private final HuggingFaceTokenizer tokenizer;
  private final String version;

  BgeTextEmbedderAdapter() {
    this.model = new BgeSmallEnV15QuantizedEmbeddingModel();
    this.tokenizer = tokenizer();
    this.version = sha256OfTheModel();
  }

  @Override
  public String version() {
    return version;
  }

  @Override
  public boolean fits(String text) {
    return tokenizer.encode(text).getIds().length <= MAX_TOKENS;
  }

  @Override
  public boolean fitsSearch(String words) {
    return fits(SEARCH_PREFIX + words);
  }

  @Override
  public List<Embedding> embedProvisions(List<String> texts) {
    return model.embedAll(texts.stream().map(TextSegment::from).toList()).content().stream()
        .map(embedding -> new Embedding(embedding.vectorAsList()))
        .toList();
  }

  @Override
  public Embedding embedSearch(String words) {
    return new Embedding(model.embed(SEARCH_PREFIX + words).content().vectorAsList());
  }

  @PreDestroy
  void close() {
    tokenizer.close();
  }

  private static HuggingFaceTokenizer tokenizer() {
    try (var file = resource(TOKENIZER_FILE)) {
      return HuggingFaceTokenizer.newInstance(
          file, Map.of("padding", "false", "truncation", "false"));
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }

  private static String sha256OfTheModel() {
    try (var files = new SequenceInputStream(resource(MODEL_FILE), resource(TOKENIZER_FILE))) {
      var digest = MessageDigest.getInstance("SHA-256");
      files.transferTo(new DigestOutputStream(OutputStream.nullOutputStream(), digest));
      return HexFormat.of().formatHex(digest.digest());
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  private static InputStream resource(String name) throws IOException {
    var file = BgeSmallEnV15QuantizedEmbeddingModel.class.getResourceAsStream(name);
    if (file == null) {
      throw new IOException("The embedding model's package has no " + name);
    }
    return file;
  }
}
