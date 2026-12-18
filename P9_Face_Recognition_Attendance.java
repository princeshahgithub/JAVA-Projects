// #9
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeMap;

public class P9_Face_Recognition_Attendance {
    static final int IMAGE_SIZE = 24;
    static final int EMBEDDING_DIMENSIONS = 128;

    enum MarkResult { MARKED_PRESENT, MARKED_LATE, ALREADY_MARKED, UNKNOWN_PERSON }
    enum Challenge { BLINK, TURN_LEFT, TURN_RIGHT, SMILE }

    static final class FaceImage {
        final double[] pixels;
        FaceImage(double[] pixels) { this.pixels = pixels.clone(); }
        double at(int x, int y) {
            int cx = Math.max(0, Math.min(IMAGE_SIZE - 1, x));
            int cy = Math.max(0, Math.min(IMAGE_SIZE - 1, y));
            return pixels[cy * IMAGE_SIZE + cx];
        }
    }

    static final class Person {
        final int id;
        final String name;
        final String department;
        final long identitySeed;
        final List<double[]> sampleEmbeddings = new ArrayList<>();
        Person(int id, String name, String department, long identitySeed) {
            this.id = id;
            this.name = name;
            this.department = department;
            this.identitySeed = identitySeed;
        }
        double[] template() {
            double[] average = new double[EMBEDDING_DIMENSIONS];
            for (double[] sample : sampleEmbeddings) {
                for (int i = 0; i < EMBEDDING_DIMENSIONS; i++) {
                    average[i] += sample[i] / sampleEmbeddings.size();
                }
            }
            return FeatureExtractor.normalize(average);
        }
    }

    static final class Match {
        final Person person;
        final double score;
        final double distance;
        final double confidence;
        double margin;
        Match(Person person, double score, double distance) {
            this.person = person;
            this.score = score;
            this.distance = distance;
            this.confidence = confidenceFromScore(score);
        }
        static double confidenceFromScore(double score) {
            return Math.max(0.0, Math.min(100.0, score / 0.85 * 100.0));
        }
    }

    static final class AttendanceRecord {
        final int personId;
        final LocalDate date;
        final LocalTime time;
        final boolean late;
        final double confidence;
        AttendanceRecord(int personId, LocalDate date, LocalTime time, boolean late, double confidence) {
            this.personId = personId;
            this.date = date;
            this.time = time;
            this.late = late;
            this.confidence = confidence;
        }
    }

    static final class SyntheticFaces {
        static double clamp01(double value) { return Math.max(0.0, Math.min(1.0, value)); }
        static double ellipse(double x, double y, double cx, double cy, double rx, double ry) {
            double dx = (x - cx) / rx;
            double dy = (y - cy) / ry;
            double d = dx * dx + dy * dy;
            return d >= 1.0 ? 0.0 : 1.0 - d;
        }
        static FaceImage generate(long identitySeed, long variationSeed, double noise, double lighting,
                double shiftX, boolean blink, double turn, boolean smile) {
            Random identity = new Random(identitySeed);
            double tone = 0.48 + identity.nextDouble() * 0.18;
            double faceRx = 7.4 + identity.nextDouble() * 1.8;
            double faceRy = 9.2 + identity.nextDouble() * 1.5;
            double eyeDx = 3.0 + identity.nextDouble() * 1.2;
            double eyeY = 9.2 + identity.nextDouble() * 1.1;
            double eyeR = 0.85 + identity.nextDouble() * 0.55;
            double browY = eyeY - 1.7 - identity.nextDouble() * 0.5;
            double noseLength = 2.6 + identity.nextDouble() * 1.3;
            double mouthY = 16.6 + identity.nextDouble() * 1.1;
            double mouthW = 2.2 + identity.nextDouble() * 1.1;
            double hairLine = 3.2 + identity.nextDouble() * 1.6;
            double waveAx = 0.25 + identity.nextDouble() * 0.55;
            double waveAy = 0.20 + identity.nextDouble() * 0.50;
            double wavePhaseA = identity.nextDouble() * Math.PI * 2.0;
            double waveBx = 0.55 + identity.nextDouble() * 0.75;
            double waveBy = -0.45 + identity.nextDouble() * 0.90;
            double wavePhaseB = identity.nextDouble() * Math.PI * 2.0;
            double[] texture = new double[IMAGE_SIZE * IMAGE_SIZE];
            for (int i = 0; i < texture.length; i++) {
                texture[i] = identity.nextDouble() * 2.0 - 1.0;
            }
            double[] smooth = new double[texture.length];
            for (int y = 0; y < IMAGE_SIZE; y++) {
                for (int x = 0; x < IMAGE_SIZE; x++) {
                    double sum = 0.0;
                    int count = 0;
                    for (int dy = -2; dy <= 2; dy++) {
                        for (int dx = -2; dx <= 2; dx++) {
                            int nx = x + dx;
                            int ny = y + dy;
                            if (nx >= 0 && nx < IMAGE_SIZE && ny >= 0 && ny < IMAGE_SIZE) {
                                sum += texture[ny * IMAGE_SIZE + nx];
                                count++;
                            }
                        }
                    }
                    smooth[y * IMAGE_SIZE + x] = sum / count;
                }
            }
            Random variation = new Random(variationSeed);
            double[] pixels = new double[IMAGE_SIZE * IMAGE_SIZE];
            double centerX = 11.5 + shiftX + turn * 1.6;
            for (int y = 0; y < IMAGE_SIZE; y++) {
                for (int x = 0; x < IMAGE_SIZE; x++) {
                    double value = 0.16 + 0.05 * Math.sin(x * 0.35) + lighting * (x - 11.5) / 24.0;
                    double face = ellipse(x, y, centerX, 11.8, faceRx, faceRy);
                    if (face > 0.0) {
                        double identityField = 0.17 * Math.sin(x * waveAx + y * waveAy + wavePhaseA)
                                + 0.12 * Math.sin(x * waveBx + y * waveBy + wavePhaseB)
                                + smooth[y * IMAGE_SIZE + x] * 0.16;
                        value = tone + identityField + lighting * (x - 11.5) / 18.0;
                        if (y < hairLine + Math.abs(x - centerX) * 0.22) {
                            value = 0.12 + smooth[y * IMAGE_SIZE + x] * 0.10;
                        }
                        double eyes = Math.max(
                                ellipse(x, y, centerX - eyeDx, eyeY, eyeR + 0.55, eyeR * 0.72),
                                ellipse(x, y, centerX + eyeDx, eyeY, eyeR + 0.55, eyeR * 0.72));
                        value -= eyes * (blink ? 0.10 : 0.52);
                        double brows = Math.max(
                                ellipse(x, y, centerX - eyeDx, browY, eyeR + 0.8, 0.42),
                                ellipse(x, y, centerX + eyeDx, browY, eyeR + 0.8, 0.42));
                        value -= brows * 0.34;
                        value -= ellipse(x, y, centerX, eyeY + noseLength, 0.75, noseLength * 0.72) * 0.16;
                        value -= ellipse(x, y, centerX - 0.75, eyeY + noseLength + 1.0, 0.42, 0.34) * 0.30;
                        value -= ellipse(x, y, centerX + 0.75, eyeY + noseLength + 1.0, 0.42, 0.34) * 0.30;
                        double mouthWidth = mouthW * (smile ? 1.45 : 1.0);
                        double mouthCurve = smile ? Math.abs(x - centerX) * 0.16 : 0.0;
                        value -= ellipse(x, y, centerX, mouthY - mouthCurve, mouthWidth, smile ? 0.72 : 0.48)
                                * (smile ? 0.42 : 0.34);
                        double cheek = Math.max(
                                ellipse(x, y, centerX - faceRx * 0.52, 14.2, 1.7, 1.2),
                                ellipse(x, y, centerX + faceRx * 0.52, 14.2, 1.7, 1.2));
                        value += cheek * 0.05;
                    }
                    value += variation.nextGaussian() * noise;
                    pixels[y * IMAGE_SIZE + x] = clamp01(value);
                }
            }
            return new FaceImage(pixels);
        }
        static FaceImage enrollmentSample(long identitySeed, int sampleIndex) {
            Random random = new Random(identitySeed * 31L + sampleIndex * 100003L);
            return generate(identitySeed, identitySeed * 131L + sampleIndex * 8191L,
                    0.010 + random.nextDouble() * 0.016,
                    -0.07 + random.nextDouble() * 0.14,
                    -0.35 + random.nextDouble() * 0.7,
                    false, -0.15 + random.nextDouble() * 0.3, false);
        }
        static FaceImage scan(long identitySeed, double noise, long variationSeed) {
            Random random = new Random(variationSeed);
            return generate(identitySeed, variationSeed, noise,
                    -0.09 + random.nextDouble() * 0.18,
                    -0.45 + random.nextDouble() * 0.9,
                    false, -0.20 + random.nextDouble() * 0.4, false);
        }
        static FaceImage challengeFrame(long identitySeed, Challenge challenge, long variationSeed) {
            return switch (challenge) {
                case BLINK -> generate(identitySeed, variationSeed, 0.02, 0.0, 0.0, true, 0.0, false);
                case TURN_LEFT -> generate(identitySeed, variationSeed, 0.02, 0.0, 0.0, false, -1.0, false);
                case TURN_RIGHT -> generate(identitySeed, variationSeed, 0.02, 0.0, 0.0, false, 1.0, false);
                case SMILE -> generate(identitySeed, variationSeed, 0.02, 0.0, 0.0, false, 0.0, true);
            };
        }
        static FaceImage neutralFrame(long identitySeed, long variationSeed) {
            return generate(identitySeed, variationSeed, 0.02, 0.0, 0.0, false, 0.0, false);
        }
    }

    static final class Preprocessor {
        static FaceImage contrastStretch(FaceImage image) {
            double min = 1.0;
            double max = 0.0;
            for (double pixel : image.pixels) {
                min = Math.min(min, pixel);
                max = Math.max(max, pixel);
            }
            double range = Math.max(1e-9, max - min);
            double[] out = new double[image.pixels.length];
            for (int i = 0; i < out.length; i++) {
                out[i] = SyntheticFaces.clamp01((image.pixels[i] - min) / range);
            }
            return new FaceImage(out);
        }
        static FaceImage histogramEqualize(FaceImage image) {
            int[] histogram = new int[256];
            for (double pixel : image.pixels) {
                histogram[(int) Math.round(SyntheticFaces.clamp01(pixel) * 255.0)]++;
            }
            int[] cumulative = new int[256];
            int running = 0;
            int firstNonZero = 0;
            for (int i = 0; i < 256; i++) {
                running += histogram[i];
                cumulative[i] = running;
                if (firstNonZero == 0 && running > 0) {
                    firstNonZero = running;
                }
            }
            double denominator = Math.max(1.0, image.pixels.length - firstNonZero);
            double[] mapping = new double[256];
            for (int i = 0; i < 256; i++) {
                mapping[i] = SyntheticFaces.clamp01((cumulative[i] - firstNonZero) / denominator);
            }
            double[] out = new double[image.pixels.length];
            for (int i = 0; i < out.length; i++) {
                out[i] = mapping[(int) Math.round(SyntheticFaces.clamp01(image.pixels[i]) * 255.0)];
            }
            return new FaceImage(out);
        }
        static FaceImage brightnessNormalize(FaceImage image) {
            double mean = mean(image);
            double std = std(image);
            double scale = std < 1e-9 ? 1.0 : 0.18 / std;
            double[] out = new double[image.pixels.length];
            for (int i = 0; i < out.length; i++) {
                out[i] = SyntheticFaces.clamp01(0.5 + (image.pixels[i] - mean) * scale);
            }
            return new FaceImage(out);
        }
        static FaceImage align(FaceImage image) {
            double weightedX = 0.0;
            double weightedY = 0.0;
            double total = 0.0;
            for (int y = 0; y < IMAGE_SIZE; y++) {
                for (int x = 0; x < IMAGE_SIZE; x++) {
                    double weight = Math.max(0.0, image.at(x, y) - 0.30);
                    weightedX += x * weight;
                    weightedY += y * weight;
                    total += weight;
                }
            }
            if (total < 1e-9) { return image; }
            int shiftX = (int) Math.round(11.5 - weightedX / total);
            int shiftY = (int) Math.round(11.8 - weightedY / total);
            shiftX = Math.max(-2, Math.min(2, shiftX));
            shiftY = Math.max(-2, Math.min(2, shiftY));
            double[] out = new double[image.pixels.length];
            for (int y = 0; y < IMAGE_SIZE; y++) {
                for (int x = 0; x < IMAGE_SIZE; x++) {
                    out[y * IMAGE_SIZE + x] = image.at(x - shiftX, y - shiftY);
                }
            }
            return new FaceImage(out);
        }
        static FaceImage process(FaceImage image) {
            FaceImage stretched = contrastStretch(align(image));
            FaceImage equalized = histogramEqualize(stretched);
            double[] blended = new double[image.pixels.length];
            for (int i = 0; i < blended.length; i++) {
                blended[i] = stretched.pixels[i] * 0.45 + equalized.pixels[i] * 0.55;
            }
            return brightnessNormalize(new FaceImage(blended));
        }
        static double mean(FaceImage image) {
            double sum = 0.0;
            for (double pixel : image.pixels) { sum += pixel; }
            return sum / image.pixels.length;
        }
        static double std(FaceImage image) {
            double mean = mean(image);
            double variance = 0.0;
            for (double pixel : image.pixels) { variance += (pixel - mean) * (pixel - mean); }
            return Math.sqrt(variance / image.pixels.length);
        }
    }

    static final class FeatureExtractor {
        static double[] normalize(double[] vector) {
            double mean = 0.0;
            for (double value : vector) { mean += value; }
            mean /= vector.length;
            double norm = 0.0;
            double[] out = new double[vector.length];
            for (int i = 0; i < vector.length; i++) {
                out[i] = vector[i] - mean;
                norm += out[i] * out[i];
            }
            norm = Math.sqrt(norm);
            if (norm < 1e-12) { return out; }
            for (int i = 0; i < out.length; i++) { out[i] /= norm; }
            return out;
        }
        static double[] extract(FaceImage processed) {
            double[] embedding = new double[EMBEDDING_DIMENSIONS];
            int index = 0;
            for (int blockY = 0; blockY < 8; blockY++) {
                for (int blockX = 0; blockX < 8; blockX++) {
                    double sum = 0.0;
                    for (int y = 0; y < 3; y++) {
                        for (int x = 0; x < 3; x++) {
                            sum += processed.at(blockX * 3 + x, blockY * 3 + y);
                        }
                    }
                    double center = processed.at(blockX * 3 + 1, blockY * 3 + 1);
                    embedding[index++] = (center - sum / 9.0) * 2.0 + (sum / 9.0 - 0.5) * 1.25;
                }
            }
            for (int cellY = 0; cellY < 4; cellY++) {
                for (int cellX = 0; cellX < 4; cellX++) {
                    double[] bins = new double[4];
                    for (int y = cellY * 6; y < cellY * 6 + 6; y++) {
                        for (int x = cellX * 6; x < cellX * 6 + 6; x++) {
                            double gx = processed.at(x + 1, y) - processed.at(x - 1, y);
                            double gy = processed.at(x, y + 1) - processed.at(x, y - 1);
                            double magnitude = Math.sqrt(gx * gx + gy * gy);
                            double angle = Math.atan2(Math.abs(gy), Math.abs(gx));
                            int bin = Math.min(3, (int) (angle / (Math.PI / 8.0)));
                            if (gx * gy < 0) { bin = 3 - bin; }
                            bins[bin] += magnitude;
                        }
                    }
                    double total = 0.0;
                    for (double bin : bins) { total += bin; }
                    for (int b = 0; b < 4; b++) {
                        embedding[index++] = (total < 1e-9 ? 0.0 : bins[b] / total - 0.25) * 0.85;
                    }
                }
            }
            return normalize(embedding);
        }
        static double[] embed(FaceImage raw) { return extract(Preprocessor.process(raw)); }
        static double cosine(double[] a, double[] b) {
            double dot = 0.0;
            for (int i = 0; i < a.length; i++) { dot += a[i] * b[i]; }
            return Math.max(-1.0, Math.min(1.0, dot));
        }
        static double euclidean(double[] a, double[] b) {
            double sum = 0.0;
            for (int i = 0; i < a.length; i++) {
                double diff = a[i] - b[i];
                sum += diff * diff;
            }
            return Math.sqrt(sum);
        }
    }

    static final class Calibration {
        final List<Double> genuine = new ArrayList<>();
        final List<Double> impostor = new ArrayList<>();
        final Map<Double, Double> accuracyByNoise = new TreeMap<>();
        double eer;
        double eerThreshold;
        double recommendedThreshold;

        double farAt(double threshold) {
            if (impostor.isEmpty()) { return 0.0; }
            long accepted = impostor.stream().filter(score -> score >= threshold).count();
            return accepted * 100.0 / impostor.size();
        }
        double frrAt(double threshold) {
            if (genuine.isEmpty()) { return 0.0; }
            long rejected = genuine.stream().filter(score -> score < threshold).count();
            return rejected * 100.0 / genuine.size();
        }
        double mean(List<Double> values) {
            return values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        }
        double min(List<Double> values) {
            return values.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        }
        double max(List<Double> values) {
            return values.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        }
    }

    static final class Liveness {
        static double regionMean(FaceImage image, int x0, int x1, int y0, int y1) {
            double sum = 0.0;
            int count = 0;
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    sum += image.at(x, y);
                    count++;
                }
            }
            return sum / count;
        }
        static double darkCentroidX(FaceImage image) {
            double weighted = 0.0;
            double total = 0.0;
            for (int y = 4; y < 21; y++) {
                for (int x = 2; x < 22; x++) {
                    double darkness = Math.max(0.0, image.at(x, y) - 0.34);
                    weighted += x * darkness;
                    total += darkness;
                }
            }
            return total < 1e-9 ? 11.5 : weighted / total;
        }
        static boolean verifyChallenge(FaceImage neutral, FaceImage frame, Challenge challenge) {
            return switch (challenge) {
                case BLINK -> regionMean(frame, 5, 18, 8, 11) > regionMean(neutral, 5, 18, 8, 11) + 0.015;
                case TURN_LEFT -> darkCentroidX(frame) < darkCentroidX(neutral) - 0.35;
                case TURN_RIGHT -> darkCentroidX(frame) > darkCentroidX(neutral) + 0.35;
                case SMILE -> regionMean(frame, 6, 17, 15, 19) < regionMean(neutral, 6, 17, 15, 19) - 0.008;
            };
        }
        static boolean verifySequence(FaceImage neutral, List<FaceImage> frames, List<Challenge> challenges) {
            if (frames.size() != challenges.size()) { return false; }
            for (int i = 0; i < challenges.size(); i++) {
                if (!verifyChallenge(neutral, frames.get(i), challenges.get(i))) {
                    return false;
                }
            }
            return true;
        }
    }

    static final class AttendanceSystem {
        final Map<Integer, Person> people = new LinkedHashMap<>();
        final Map<LocalDate, Map<Integer, AttendanceRecord>> records = new TreeMap<>();
        final Set<LocalDate> sessionDates = new LinkedHashSet<>();
        double confidenceThreshold = 80.0;
        double marginThreshold = 2.0;
        LocalTime lateCutoff = LocalTime.of(9, 30);

        boolean enroll(Person person, int sampleCount) {
            if (people.containsKey(person.id)) { return false; }
            for (int i = 0; i < sampleCount; i++) {
                person.sampleEmbeddings.add(FeatureExtractor.embed(
                        SyntheticFaces.enrollmentSample(person.identitySeed, i)));
            }
            people.put(person.id, person);
            return true;
        }
        void addSample(Person person) {
            int index = person.sampleEmbeddings.size();
            person.sampleEmbeddings.add(FeatureExtractor.embed(
                    SyntheticFaces.enrollmentSample(person.identitySeed, index + 40)));
        }
        List<Match> rankMatches(double[] scanEmbedding) {
            List<Match> matches = new ArrayList<>();
            double[] weights = {0.50, 0.30, 0.20};
            for (Person person : people.values()) {
                List<Double> sampleScores = new ArrayList<>();
                for (double[] sample : person.sampleEmbeddings) {
                    sampleScores.add(FeatureExtractor.cosine(scanEmbedding, sample));
                }
                sampleScores.sort(Comparator.reverseOrder());
                double weighted = 0.0;
                double weightSum = 0.0;
                for (int i = 0; i < Math.min(3, sampleScores.size()); i++) {
                    weighted += sampleScores.get(i) * weights[i];
                    weightSum += weights[i];
                }
                double score = weightSum == 0.0 ? 0.0 : weighted / weightSum;
                matches.add(new Match(person, score,
                        FeatureExtractor.euclidean(scanEmbedding, person.template())));
            }
            matches.sort(Comparator.comparingDouble((Match m) -> m.confidence).reversed());
            for (int i = 0; i < matches.size(); i++) {
                double next = i + 1 < matches.size() ? matches.get(i + 1).confidence : 0.0;
                matches.get(i).margin = matches.get(i).confidence - next;
            }
            return matches;
        }
        Match recognize(double[] scanEmbedding) {
            List<Match> ranked = rankMatches(scanEmbedding);
            if (ranked.isEmpty() || ranked.get(0).confidence < confidenceThreshold
                    || ranked.get(0).margin < marginThreshold) {
                return null;
            }
            return ranked.get(0);
        }
        MarkResult markAttendance(int personId, LocalDate date, LocalTime time, double confidence) {
            if (!people.containsKey(personId)) { return MarkResult.UNKNOWN_PERSON; }
            sessionDates.add(date);
            Map<Integer, AttendanceRecord> day = records.computeIfAbsent(date, d -> new LinkedHashMap<>());
            if (day.containsKey(personId)) { return MarkResult.ALREADY_MARKED; }
            boolean late = time.isAfter(lateCutoff);
            day.put(personId, new AttendanceRecord(personId, date, time, late, confidence));
            return late ? MarkResult.MARKED_LATE : MarkResult.MARKED_PRESENT;
        }
        List<Person> absentOn(LocalDate date) {
            Map<Integer, AttendanceRecord> day = records.getOrDefault(date, Map.of());
            List<Person> absent = new ArrayList<>();
            for (Person person : people.values()) {
                if (!day.containsKey(person.id)) { absent.add(person); }
            }
            return absent;
        }
        int presentCountInMonth(int personId, int year, int month) {
            int count = 0;
            for (Map.Entry<LocalDate, Map<Integer, AttendanceRecord>> entry : records.entrySet()) {
                LocalDate date = entry.getKey();
                if (date.getYear() == year && date.getMonthValue() == month
                        && entry.getValue().containsKey(personId)) {
                    count++;
                }
            }
            return count;
        }
        int sessionDaysInMonth(int year, int month) {
            int count = 0;
            for (LocalDate date : sessionDates) {
                if (date.getYear() == year && date.getMonthValue() == month) { count++; }
            }
            return count;
        }
        double monthlyPercentage(int personId, int year, int month) {
            int sessions = sessionDaysInMonth(year, month);
            return sessions == 0 ? 0.0 : presentCountInMonth(personId, year, month) * 100.0 / sessions;
        }
        Calibration calibrate() {
            Calibration calibration = new Calibration();
            double[] noiseLevels = {0.02, 0.05, 0.08, 0.12};
            for (double noise : noiseLevels) {
                int trials = 0;
                int correct = 0;
                for (Person person : people.values()) {
                    for (int i = 0; i < 12; i++) {
                        FaceImage scan = SyntheticFaces.scan(person.identitySeed, noise,
                                700000L + person.id * 1009L + i * 97L + (int) (noise * 1000));
                        List<Match> ranked = rankMatches(FeatureExtractor.embed(scan));
                        if (!ranked.isEmpty()) {
                            trials++;
                            if (ranked.get(0).person.id == person.id) { correct++; }
                            if (noise == 0.05) {
                                for (Match match : ranked) {
                                    if (match.person.id == person.id) {
                                        calibration.genuine.add(match.confidence);
                                    } else {
                                        calibration.impostor.add(match.confidence);
                                    }
                                }
                            }
                        }
                    }
                }
                calibration.accuracyByNoise.put(noise, trials == 0 ? 0.0 : correct * 100.0 / trials);
            }
            for (int i = 0; i < 80; i++) {
                FaceImage scan = SyntheticFaces.scan(900000L + i * 15485863L, 0.05, 800000L + i * 131L);
                List<Match> ranked = rankMatches(FeatureExtractor.embed(scan));
                if (!ranked.isEmpty()) {
                    calibration.impostor.add(ranked.get(0).confidence);
                }
            }
            double bestDifference = Double.MAX_VALUE;
            for (double threshold = 40.0; threshold <= 99.0; threshold += 0.5) {
                double far = calibration.farAt(threshold);
                double frr = calibration.frrAt(threshold);
                double difference = Math.abs(far - frr);
                if (difference < bestDifference) {
                    bestDifference = difference;
                    calibration.eerThreshold = threshold;
                    calibration.eer = (far + frr) / 2.0;
                }
            }
            calibration.recommendedThreshold = Math.max(55.0, Math.min(96.0, calibration.eerThreshold + 2.0));
            return calibration;
        }
        int currentStreak(int personId) {
            List<LocalDate> dates = new ArrayList<>(sessionDates);
            dates.sort(Comparator.reverseOrder());
            int streak = 0;
            for (LocalDate date : dates) {
                if (records.getOrDefault(date, Map.of()).containsKey(personId)) {
                    streak++;
                } else {
                    break;
                }
            }
            return streak;
        }
        int longestStreak(int personId) {
            List<LocalDate> dates = new ArrayList<>(sessionDates);
            dates.sort(Comparator.naturalOrder());
            int best = 0;
            int current = 0;
            for (LocalDate date : dates) {
                if (records.getOrDefault(date, Map.of()).containsKey(personId)) {
                    current++;
                    best = Math.max(best, current);
                } else {
                    current = 0;
                }
            }
            return best;
        }
        double punctualityScore(int personId) {
            double total = 0.0;
            int count = 0;
            for (Map<Integer, AttendanceRecord> day : records.values()) {
                AttendanceRecord record = day.get(personId);
                if (record != null) {
                    int minutesLate = (int) java.time.Duration.between(lateCutoff, record.time).toMinutes();
                    total += Math.max(0.0, Math.min(100.0, 100.0 - Math.max(0, minutesLate) * 1.5
                            + Math.max(0, -minutesLate) * 0.1));
                    count++;
                }
            }
            return count == 0 ? 0.0 : total / count;
        }
    }

    static AttendanceSystem seededSystem() {
        AttendanceSystem system = new AttendanceSystem();
        Object[][] seedPeople = {
            {101, "Asha Verma", "Engineering"},
            {102, "Rohan Mehta", "Engineering"},
            {103, "Meera Nair", "Design"},
            {104, "Karan Singh", "Sales"},
            {105, "Priya Sharma", "Human Resources"},
            {106, "Arjun Patel", "Engineering"},
            {107, "Sneha Reddy", "Design"},
            {108, "Vikram Rao", "Sales"}
        };
        for (Object[] row : seedPeople) {
            int id = (Integer) row[0];
            system.enroll(new Person(id, (String) row[1], (String) row[2], id * 7919L), 5);
        }
        LocalDate today = LocalDate.now();
        Random random = new Random(20261217L);
        int seededDays = 0;
        LocalDate cursor = today.minusDays(1);
        while (seededDays < 10) {
            if (cursor.getDayOfWeek().getValue() <= 5) {
                system.sessionDates.add(cursor);
                for (Person person : system.people.values()) {
                    if (random.nextDouble() < 0.88) {
                        int minute = 8 * 60 + 45 + random.nextInt(75);
                        system.markAttendance(person.id, cursor,
                                LocalTime.of(minute / 60, minute % 60),
                                92.0 + random.nextDouble() * 7.0);
                    }
                }
                seededDays++;
            }
            cursor = cursor.minusDays(1);
        }
        return system;
    }

    static final class InputClosed extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    static final class Console {
        final Scanner scanner = new Scanner(System.in);
        String line(String prompt) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) { throw new InputClosed(); }
            return scanner.nextLine().trim();
        }
        int integer(String prompt, int min, int max) {
            while (true) {
                String text = line(prompt);
                try {
                    int value = Integer.parseInt(text);
                    if (value >= min && value <= max) { return value; }
                } catch (NumberFormatException ignored) {
                    System.out.println("Enter a whole number between " + min + " and " + max + ".");
                    continue;
                }
                System.out.println("Enter a whole number between " + min + " and " + max + ".");
            }
        }
        double decimal(String prompt, double min, double max) {
            while (true) {
                String text = line(prompt);
                try {
                    double value = Double.parseDouble(text);
                    if (value >= min && value <= max) { return value; }
                } catch (NumberFormatException ignored) {
                    System.out.println("Enter a number between " + min + " and " + max + ".");
                    continue;
                }
                System.out.println("Enter a number between " + min + " and " + max + ".");
            }
        }
    }

    static String fmt(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    static void printFace(FaceImage image) {
        String shades = " .:-=+*#%@";
        for (int y = 0; y < IMAGE_SIZE; y += 2) {
            StringBuilder line = new StringBuilder("    ");
            for (int x = 0; x < IMAGE_SIZE; x++) {
                int index = (int) Math.round(SyntheticFaces.clamp01(image.at(x, y)) * (shades.length() - 1));
                line.append(shades.charAt(index));
            }
            System.out.println(line);
        }
    }

    static void handleScan(AttendanceSystem system, FaceImage rawScan, String label) {
        FaceImage processed = Preprocessor.process(rawScan);
        double[] embedding = FeatureExtractor.extract(processed);
        List<Match> ranked = system.rankMatches(embedding);
        System.out.println(label);
        printFace(processed);
        System.out.println("Pipeline: 24x24 synthetic face -> centroid alignment -> contrast stretch -> histogram equalization"
                + " -> brightness normalization -> 128-dimension embedding.");
        System.out.println("Top matches by k-NN weighted vote across enrollment samples:");
        for (int i = 0; i < Math.min(3, ranked.size()); i++) {
            Match match = ranked.get(i);
            System.out.println("  " + (i + 1) + ". " + match.person.name + " (" + match.person.department
                    + ") confidence " + fmt(match.confidence) + "% margin " + fmt(match.margin)
                    + " cosine " + fmt(match.score) + " distance " + fmt(match.distance));
        }
        Match best = system.recognize(embedding);
        if (best == null) {
            System.out.println("Result: UNKNOWN or ambiguous face. Attendance not marked. Threshold "
                    + fmt(system.confidenceThreshold) + "%, minimum margin " + fmt(system.marginThreshold) + ".");
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        MarkResult result = system.markAttendance(best.person.id, now.toLocalDate(), now.toLocalTime(),
                best.confidence);
        switch (result) {
            case MARKED_PRESENT -> System.out.println("Result: recognized " + best.person.name
                    + ". Attendance marked PRESENT at "
                    + now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) + ".");
            case MARKED_LATE -> System.out.println("Result: recognized " + best.person.name
                    + ". Attendance marked LATE at "
                    + now.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
                    + " (cutoff " + system.lateCutoff + ").");
            case ALREADY_MARKED -> System.out.println("Result: recognized " + best.person.name
                    + ". Attendance was already marked today, duplicate prevented.");
            case UNKNOWN_PERSON -> System.out.println("Result: unknown person record.");
        }
    }

    static void printPeople(AttendanceSystem system) {
        System.out.println("Enrolled people: " + system.people.size());
        for (Person person : system.people.values()) {
            System.out.println("  " + person.id + " | " + person.name + " | " + person.department
                    + " | samples " + person.sampleEmbeddings.size() + " | embedding 128 dimensions");
        }
    }

    static void printToday(AttendanceSystem system) {
        LocalDate today = LocalDate.now();
        Map<Integer, AttendanceRecord> day = system.records.getOrDefault(today, Map.of());
        System.out.println("Attendance for " + today + ": " + day.size() + " present, "
                + system.absentOn(today).size() + " absent");
        for (AttendanceRecord record : day.values()) {
            Person person = system.people.get(record.personId);
            System.out.println("  PRESENT " + person.name + " at "
                    + record.time.format(DateTimeFormatter.ofPattern("HH:mm"))
                    + (record.late ? " LATE" : "") + " confidence " + fmt(record.confidence) + "%");
        }
        for (Person person : system.absentOn(today)) {
            System.out.println("  ABSENT " + person.name + " (" + person.department + ")");
        }
    }

    static void printReports(AttendanceSystem system) {
        LocalDate today = LocalDate.now();
        int year = today.getYear();
        int month = today.getMonthValue();
        System.out.println("Monthly report for " + today.getMonth() + " " + year
                + " across " + system.sessionDaysInMonth(year, month) + " session days:");
        Map<String, double[]> departments = new TreeMap<>();
        for (Person person : system.people.values()) {
            int present = system.presentCountInMonth(person.id, year, month);
            double percentage = system.monthlyPercentage(person.id, year, month);
            System.out.println("  " + person.name + " | " + person.department + " | present " + present
                    + " | " + fmt(percentage) + "%");
            double[] totals = departments.computeIfAbsent(person.department, d -> new double[2]);
            totals[0] += percentage;
            totals[1] += 1;
        }
        System.out.println("Department averages:");
        for (Map.Entry<String, double[]> entry : departments.entrySet()) {
            System.out.println("  " + entry.getKey() + ": "
                    + fmt(entry.getValue()[0] / entry.getValue()[1]) + "%");
        }
    }

    static void printCsv(AttendanceSystem system) {
        System.out.println("date,person_id,name,department,time,status,confidence_percent");
        for (Map.Entry<LocalDate, Map<Integer, AttendanceRecord>> entry : system.records.entrySet()) {
            for (AttendanceRecord record : entry.getValue().values()) {
                Person person = system.people.get(record.personId);
                System.out.println(entry.getKey() + "," + person.id + "," + person.name + ","
                        + person.department + "," + record.time.format(DateTimeFormatter.ofPattern("HH:mm"))
                        + "," + (record.late ? "LATE" : "PRESENT") + "," + fmt(record.confidence));
            }
        }
    }

    static void printCalibration(AttendanceSystem system) {
        Calibration calibration = system.calibrate();
        System.out.println("Calibration on synthetic genuine and impostor scores:");
        System.out.println("  Genuine scores: n=" + calibration.genuine.size()
                + " mean " + fmt(calibration.mean(calibration.genuine))
                + "% min " + fmt(calibration.min(calibration.genuine))
                + "% max " + fmt(calibration.max(calibration.genuine)) + "%");
        System.out.println("  Impostor scores: n=" + calibration.impostor.size()
                + " mean " + fmt(calibration.mean(calibration.impostor))
                + "% min " + fmt(calibration.min(calibration.impostor))
                + "% max " + fmt(calibration.max(calibration.impostor)) + "%");
        System.out.println("  ROC points (threshold, FAR, FRR):");
        for (double threshold : new double[] {50, 60, 70, 75, 80, 85, 90, 95}) {
            System.out.println("    " + fmt(threshold) + "%  FAR " + fmt(calibration.farAt(threshold))
                    + "%  FRR " + fmt(calibration.frrAt(threshold)) + "%");
        }
        System.out.println("  Equal error rate: " + fmt(calibration.eer) + "% at threshold "
                + fmt(calibration.eerThreshold) + "%");
        System.out.println("  Recommended adaptive threshold: " + fmt(calibration.recommendedThreshold) + "%");
        System.out.println("  Current threshold " + fmt(system.confidenceThreshold) + "% gives FAR "
                + fmt(calibration.farAt(system.confidenceThreshold)) + "% and FRR "
                + fmt(calibration.frrAt(system.confidenceThreshold)) + "%.");
        System.out.println("  Top-1 accuracy by scan noise:");
        for (Map.Entry<Double, Double> entry : calibration.accuracyByNoise.entrySet()) {
            System.out.println("    noise " + fmt(entry.getKey()) + ": " + fmt(entry.getValue()) + "%");
        }
    }

    static void printStatistics(AttendanceSystem system) {
        Calibration calibration = system.calibrate();
        System.out.println("Recognition statistics on simulated scans:");
        System.out.println("  Enrolled people: " + system.people.size());
        for (Map.Entry<Double, Double> entry : calibration.accuracyByNoise.entrySet()) {
            System.out.println("  Noise " + fmt(entry.getKey()) + " top-1 accuracy "
                    + fmt(entry.getValue()) + "%");
        }
        System.out.println("  EER " + fmt(calibration.eer) + "% at threshold "
                + fmt(calibration.eerThreshold) + "%");
        System.out.println("  Confidence threshold: " + fmt(system.confidenceThreshold)
                + "%, margin threshold: " + fmt(system.marginThreshold));
        System.out.println("  Session days recorded: " + system.sessionDates.size());
    }

    static void printAnalytics(AttendanceSystem system) {
        System.out.println("Attendance analytics:");
        for (Person person : system.people.values()) {
            int present = 0;
            int veryLate = 0;
            for (Map<Integer, AttendanceRecord> day : system.records.values()) {
                AttendanceRecord record = day.get(person.id);
                if (record != null) {
                    present++;
                    if (record.time.isAfter(system.lateCutoff.plusMinutes(60))) {
                        veryLate++;
                    }
                }
            }
            double attendanceRate = system.sessionDates.isEmpty() ? 0.0
                    : present * 100.0 / system.sessionDates.size();
            List<String> flags = new ArrayList<>();
            if (veryLate > 0) { flags.add("very late x" + veryLate); }
            if (attendanceRate < 75.0 && system.sessionDates.size() >= 5) {
                flags.add("frequent absence");
            }
            System.out.println("  " + person.name + " | attendance " + fmt(attendanceRate)
                    + "% | current streak " + system.currentStreak(person.id)
                    + " | longest streak " + system.longestStreak(person.id)
                    + " | punctuality " + fmt(system.punctualityScore(person.id))
                    + (flags.isEmpty() ? "" : " | flags: " + String.join(", ", flags)));
        }
        System.out.println("Department weekday attendance heatmap (percent present):");
        Map<String, Map<DayOfWeek, double[]>> heatmap = new TreeMap<>();
        for (LocalDate date : system.sessionDates) {
            Map<Integer, AttendanceRecord> day = system.records.getOrDefault(date, Map.of());
            for (Person person : system.people.values()) {
                double[] cell = heatmap.computeIfAbsent(person.department, d -> new TreeMap<>())
                        .computeIfAbsent(date.getDayOfWeek(), d -> new double[2]);
                cell[1] += 1;
                if (day.containsKey(person.id)) { cell[0] += 1; }
            }
        }
        for (Map.Entry<String, Map<DayOfWeek, double[]>> entry : heatmap.entrySet()) {
            StringBuilder line = new StringBuilder("  " + entry.getKey() + ": ");
            for (DayOfWeek day : DayOfWeek.values()) {
                if (day.getValue() > 5) { continue; }
                double[] cell = entry.getValue().get(day);
                double percent = cell == null || cell[1] == 0 ? 0.0 : cell[0] * 100.0 / cell[1];
                line.append(day.name().substring(0, 3)).append(' ').append(fmt(percent)).append("%  ");
            }
            System.out.println(line);
        }
    }

    static void runLivenessScan(AttendanceSystem system, Console console) {
        int id = console.integer("Person ID for liveness scan: ", 1, 999999);
        Person person = system.people.get(id);
        if (person == null) {
            System.out.println("No enrolled person with ID " + id + ".");
            return;
        }
        List<Challenge> challenges = List.of(Challenge.BLINK, Challenge.TURN_LEFT, Challenge.SMILE);
        System.out.println("Liveness challenge sequence: BLINK -> TURN_LEFT -> SMILE");
        int mode = console.integer("Enter 1 for live person, 2 for static photo replay: ", 1, 2);
        FaceImage neutral = SyntheticFaces.neutralFrame(person.identitySeed, 4242L);
        List<FaceImage> frames = new ArrayList<>();
        for (int i = 0; i < challenges.size(); i++) {
            if (mode == 1) {
                frames.add(SyntheticFaces.challengeFrame(person.identitySeed, challenges.get(i), 5000L + i));
            } else {
                frames.add(neutral);
            }
        }
        boolean live = Liveness.verifySequence(neutral, frames, challenges);
        if (!live) {
            System.out.println("Liveness FAILED: static replay detected. Attendance not marked.");
            return;
        }
        System.out.println("Liveness PASSED: blink, head turn, and smile verified against the neutral frame.");
        handleScan(system, SyntheticFaces.scan(person.identitySeed, 0.04, System.nanoTime()),
                "Liveness-verified scan of " + person.name + ":");
    }

    static void runMenu() {
        AttendanceSystem system = seededSystem();
        Console console = new Console();
        System.out.println("P9 Face Recognition Attendance, enhanced");
        System.out.println("Synthetic 24x24 grayscale faces are preprocessed with contrast stretch,");
        System.out.println("histogram equalization, and brightness normalization, then embedded into");
        System.out.println("128 dimensions from intensity cells and gradient histograms.");
        System.out.println("This program has no camera and does not use OpenCV or JavaCV.");
        System.out.println("Sample data loaded: " + system.people.size() + " people, "
                + system.sessionDates.size() + " seeded session days.");
        try {
            while (true) {
                System.out.println();
                System.out.println("1 Enroll person with 5 samples");
                System.out.println("2 Add face sample to person");
                System.out.println("3 Scan simulated face of enrolled person");
                System.out.println("4 Scan unknown face");
                System.out.println("5 View enrolled people and synthetic face");
                System.out.println("6 Today attendance");
                System.out.println("7 Monthly and department reports");
                System.out.println("8 Export attendance CSV");
                System.out.println("9 Threshold settings");
                System.out.println("10 Recognition statistics");
                System.out.println("11 Calibration, ROC, and EER");
                System.out.println("12 Liveness challenge scan");
                System.out.println("13 Attendance analytics");
                System.out.println("0 Exit");
                int choice = console.integer("Choice: ", 0, 13);
                switch (choice) {
                    case 0 -> {
                        System.out.println("Goodbye.");
                        return;
                    }
                    case 1 -> {
                        int id = console.integer("Person ID: ", 1, 999999);
                        String name = console.line("Name: ");
                        String department = console.line("Department: ");
                        if (name.isEmpty() || department.isEmpty()) {
                            System.out.println("Name and department must not be empty.");
                        } else if (system.enroll(new Person(id, name, department, id * 7919L), 5)) {
                            System.out.println("Enrolled " + name
                                    + " with 5 lighting and pose variation samples.");
                            printFace(Preprocessor.process(
                                    SyntheticFaces.neutralFrame(id * 7919L, 99L)));
                        } else {
                            System.out.println("ID " + id + " is already enrolled.");
                        }
                    }
                    case 2 -> {
                        int id = console.integer("Person ID: ", 1, 999999);
                        Person person = system.people.get(id);
                        if (person == null) {
                            System.out.println("No enrolled person with ID " + id + ".");
                        } else {
                            system.addSample(person);
                            System.out.println("Sample added for " + person.name + ". Total samples: "
                                    + person.sampleEmbeddings.size() + ".");
                        }
                    }
                    case 3 -> {
                        int id = console.integer("Person ID to simulate: ", 1, 999999);
                        Person person = system.people.get(id);
                        if (person == null) {
                            System.out.println("No enrolled person with ID " + id + ".");
                        } else {
                            double noise = console.decimal("Scan noise 0.00 to 0.30: ", 0.0, 0.30);
                            handleScan(system,
                                    SyntheticFaces.scan(person.identitySeed, noise, System.nanoTime()),
                                    "Simulated scan of " + person.name + " with noise " + fmt(noise) + ":");
                        }
                    }
                    case 4 -> handleScan(system,
                            SyntheticFaces.scan(System.nanoTime(), 0.05, System.nanoTime()),
                            "Simulated scan of an unknown face:");
                    case 5 -> {
                        printPeople(system);
                        int id = console.integer("Person ID for face, 0 to skip: ", 0, 999999);
                        Person person = system.people.get(id);
                        if (person != null) {
                            System.out.println("Preprocessed synthetic face for " + person.name + ":");
                            printFace(Preprocessor.process(
                                    SyntheticFaces.neutralFrame(person.identitySeed, 99L)));
                        } else if (id != 0) {
                            System.out.println("No enrolled person with ID " + id + ".");
                        }
                    }
                    case 6 -> printToday(system);
                    case 7 -> printReports(system);
                    case 8 -> printCsv(system);
                    case 9 -> {
                        System.out.println("Current confidence threshold: "
                                + fmt(system.confidenceThreshold) + "%");
                        System.out.println("Current margin threshold: " + fmt(system.marginThreshold));
                        System.out.println("Current late cutoff: " + system.lateCutoff);
                        int mode = console.integer(
                                "Enter 1 to apply calibration recommendation, 2 for manual: ", 1, 2);
                        if (mode == 1) {
                            Calibration calibration = system.calibrate();
                            system.confidenceThreshold = calibration.recommendedThreshold;
                            System.out.println("Adaptive threshold applied: "
                                    + fmt(system.confidenceThreshold) + "% (EER "
                                    + fmt(calibration.eer) + "%).");
                        } else {
                            system.confidenceThreshold = console.decimal(
                                    "New confidence threshold 50 to 99.9: ", 50.0, 99.9);
                        }
                        system.marginThreshold = console.decimal(
                                "New margin threshold 0 to 20: ", 0.0, 20.0);
                        int hour = console.integer("Late cutoff hour 0 to 23: ", 0, 23);
                        int minute = console.integer("Late cutoff minute 0 to 59: ", 0, 59);
                        system.lateCutoff = LocalTime.of(hour, minute);
                        System.out.println("Settings updated: threshold " + fmt(system.confidenceThreshold)
                                + "%, margin " + fmt(system.marginThreshold)
                                + ", late cutoff " + system.lateCutoff + ".");
                    }
                    case 10 -> printStatistics(system);
                    case 11 -> printCalibration(system);
                    case 12 -> runLivenessScan(system, console);
                    case 13 -> printAnalytics(system);
                    default -> System.out.println("Unknown choice.");
                }
            }
        } catch (InputClosed e) {
            System.out.println("Input closed. Exiting.");
        }
    }

    static void check(boolean condition, String label) {
        System.out.println((condition ? "PASS " : "FAIL ") + label);
        if (!condition) {
            throw new IllegalStateException("Selftest failed: " + label);
        }
    }

    static void runSelftest() {
        AttendanceSystem system = seededSystem();
        Person asha = system.people.get(101);
        FaceImage raw = SyntheticFaces.scan(asha.identitySeed, 0.03, 123456L);
        FaceImage processed = Preprocessor.process(raw);
        check(Math.abs(Preprocessor.mean(processed) - 0.5) < 0.03,
                "brightness normalization centers mean near 0.50, actual " + fmt(Preprocessor.mean(processed)));
        check(Preprocessor.std(processed) > 0.08 && Preprocessor.std(processed) < 0.24,
                "preprocessing keeps controlled contrast, std " + fmt(Preprocessor.std(processed)));
        FaceImage stretched = Preprocessor.contrastStretch(raw);
        double min = Arrays.stream(stretched.pixels).min().orElse(1.0);
        double max = Arrays.stream(stretched.pixels).max().orElse(0.0);
        check(min < 0.01 && max > 0.99, "contrast stretch spans the full range");
        double[] embedding = FeatureExtractor.embed(raw);
        double norm = Math.sqrt(Arrays.stream(embedding).map(v -> v * v).sum());
        check(embedding.length == 128, "embedding has 128 dimensions");
        check(Math.abs(norm - 1.0) < 1e-9, "embedding L2 norm is 1");
        List<Match> ranked = system.rankMatches(embedding);
        check(ranked.get(0).person.id == 101, "noisy scan identifies Asha, confidence "
                + fmt(ranked.get(0).confidence) + "% margin " + fmt(ranked.get(0).margin));
        check(system.recognize(embedding) != null, "genuine scan accepted at default threshold");
        FaceImage unknown = SyntheticFaces.scan(987654321L, 0.05, 777L);
        check(system.recognize(FeatureExtractor.embed(unknown)) == null,
                "unknown face rejected by threshold or margin");
        Calibration calibration = system.calibrate();
        check(calibration.mean(calibration.genuine) > calibration.mean(calibration.impostor) + 5.0,
                "genuine mean " + fmt(calibration.mean(calibration.genuine))
                        + "% separates from impostor mean "
                        + fmt(calibration.mean(calibration.impostor)) + "%");
        check(calibration.eer >= 0.0 && calibration.eer < 25.0,
                "EER in sane range: " + fmt(calibration.eer) + "% at threshold "
                        + fmt(calibration.eerThreshold) + "%");
        check(calibration.accuracyByNoise.get(0.02) >= 90.0,
                "low-noise top-1 accuracy " + fmt(calibration.accuracyByNoise.get(0.02)) + "%");
        List<Challenge> challenges = List.of(Challenge.BLINK, Challenge.TURN_LEFT, Challenge.SMILE);
        FaceImage neutral = SyntheticFaces.neutralFrame(asha.identitySeed, 4242L);
        List<FaceImage> liveFrames = new ArrayList<>();
        for (int i = 0; i < challenges.size(); i++) {
            liveFrames.add(SyntheticFaces.challengeFrame(asha.identitySeed, challenges.get(i), 5000L + i));
        }
        System.out.println("Liveness metrics blink " + fmt(Liveness.regionMean(liveFrames.get(0), 5, 18, 8, 11)
                - Liveness.regionMean(neutral, 5, 18, 8, 11))
                + " turn " + fmt(Liveness.darkCentroidX(liveFrames.get(1)) - Liveness.darkCentroidX(neutral))
                + " smile " + fmt(Liveness.regionMean(liveFrames.get(2), 6, 17, 15, 19)
                - Liveness.regionMean(neutral, 6, 17, 15, 19)));
        check(Liveness.verifySequence(neutral, liveFrames, challenges),
                "live challenge sequence accepted");
        check(!Liveness.verifySequence(neutral, List.of(neutral, neutral, neutral), challenges),
                "static photo replay rejected");
        AttendanceSystem fixture = new AttendanceSystem();
        fixture.enroll(new Person(101, "Asha Verma", "Engineering", 101 * 7919L), 5);
        fixture.enroll(new Person(102, "Rohan Mehta", "Engineering", 102 * 7919L), 5);
        LocalDate day = LocalDate.of(2026, 12, 17);
        check(fixture.markAttendance(101, day, LocalTime.of(9, 10), 98.0) == MarkResult.MARKED_PRESENT,
                "on-time scan marked present");
        check(fixture.markAttendance(101, day, LocalTime.of(9, 12), 97.0) == MarkResult.ALREADY_MARKED,
                "duplicate same-day scan prevented");
        check(fixture.markAttendance(102, day, LocalTime.of(9, 45), 96.0) == MarkResult.MARKED_LATE,
                "scan after 09:30 cutoff marked late");
        fixture.markAttendance(101, LocalDate.of(2026, 12, 16), LocalTime.of(9, 5), 98.0);
        fixture.sessionDates.add(LocalDate.of(2026, 12, 15));
        fixture.sessionDates.add(LocalDate.of(2026, 12, 14));
        check(Math.abs(fixture.monthlyPercentage(101, 2026, 12) - 50.0) < 1e-9,
                "Asha monthly percentage exactly 50");
        check(Math.abs(fixture.monthlyPercentage(102, 2026, 12) - 25.0) < 1e-9,
                "Rohan monthly percentage exactly 25");
        check(fixture.currentStreak(101) == 2, "current streak counts consecutive sessions");
        check(fixture.punctualityScore(101) > fixture.punctualityScore(102),
                "punctuality score ranks on-time above late");
        System.out.println("Selftest complete: all checks passed.");
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("selftest")) {
            runSelftest();
            return;
        }
        runMenu();
    }
}
