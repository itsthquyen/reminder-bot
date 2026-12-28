package vn.botnhacviec.phraseguess.utils;

import vn.botnhacviec.phraseguess.dto.IntentGuess;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.zip.GZIPInputStream;

/** Mô hình đã train sẵn: mỗi mẩu chữ cộng điểm cho từng nhãn. Tệp do scripts/intent-model/train.mjs tạo. */
public final class LinearModel {

    private static final int HASH_START = (int) 2166136261L;
    private static final int HASH_STEP = 16777619;

    private final int mask;
    private final List<String> labels;
    private final float[] scale;
    private final byte[] weights;

    private LinearModel(int bits, List<String> labels, float[] scale, byte[] weights) {
        this.mask = (1 << bits) - 1;
        this.labels = labels;
        this.scale = scale;
        this.weights = weights;
    }

    public static LinearModel load(String resource) {
        return open(resource, LinearModel::read);
    }

    /** Tệp chứa nhiều mô hình, mỗi mô hình một tên. */
    public static Map<String, LinearModel> loadAll(String resource) {
        return open(resource, in -> {
            var models = new HashMap<String, LinearModel>();
            for (int left = in.readInt(); left > 0; left--) models.put(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8), read(in));
            return models;
        });
    }

    private interface Reader<T> {
        T read(DataInputStream in) throws IOException;
    }

    private static LinearModel read(DataInputStream in) throws IOException {
        int bits = in.readInt();
        var labels = List.of(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8).split("\n"));
        float[] scale = new float[labels.size()];
        for (int k = 0; k < scale.length; k++) scale[k] = in.readFloat();
        byte[] weights = in.readNBytes((1 << bits) * labels.size());
        if (weights.length != (1 << bits) * labels.size()) throw new EOFException();
        return new LinearModel(bits, labels, scale, weights);
    }

    private static <T> T open(String resource, Reader<T> reader) {
        try (var raw = LinearModel.class.getResourceAsStream(resource)) {
            if (raw == null) throw new IllegalStateException(resource);
            return reader.read(new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw))));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** FNV-1a trên từng ký tự UTF-16, giống hệt bên Node. */
    public int bucket(String feature) {
        int h = HASH_START;
        for (int i = 0; i < feature.length(); i++) h = (h ^ feature.charAt(i)) * HASH_STEP;
        return (h ^ (h >>> 15)) & mask;
    }

    public List<String> labels() {
        return labels;
    }

    /** Mọi nhãn, chắc nhất đứng đầu. */
    public List<IntentGuess> rank(Collection<Integer> buckets) {
        double[] score = probabilities(buckets);
        return IntStream.range(0, score.length).mapToObj(k -> new IntentGuess(labels.get(k), score[k]))
                .sorted(Comparator.comparingDouble(IntentGuess::sure).reversed()).toList();
    }

    private double[] probabilities(Collection<Integer> buckets) {
        int size = labels.size();
        long[] sum = new long[size];
        for (int bucket : buckets) for (int k = 0, at = bucket * size; k < size; k++) sum[k] += weights[at + k];
        double[] score = new double[size];
        double max = Double.NEGATIVE_INFINITY, total = 0, norm = 1 / Math.sqrt(buckets.size());
        for (int k = 0; k < size; k++) max = Math.max(max, score[k] = sum[k] * (double) scale[k] * norm);
        for (int k = 0; k < size; k++) total += score[k] = Math.exp(score[k] - max);
        for (int k = 0; k < size; k++) score[k] /= total;
        return score;
    }
}
