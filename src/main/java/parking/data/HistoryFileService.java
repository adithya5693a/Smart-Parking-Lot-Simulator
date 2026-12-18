package parking.data;

import parking.api.StoreException;
import parking.api.Visit;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** UTF-8 CSV export and bounded, strict UTF-8 file preview. */
public final class HistoryFileService {
    private static final long MAX_PREVIEW_BYTES = 1024L * 1024L;

    private HistoryFileService() {}

    public static void exportVisits(List<Visit> visits, Path file) throws StoreException {
        DataValidator.file(file);
        if (visits == null) {
            throw new StoreException("Visit list is required");
        }
        Path target = file.toAbsolutePath().normalize();
        boolean created = false;
        try {
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            // CREATE_NEW behavior prevents an export from silently replacing an existing file.
            Files.createFile(target);
            created = true;
            // [U4 | FileOutputStream and BufferedOutputStream]
            // [U3 | StringBuilder and UTF-8 string construction]
            try (FileOutputStream fileOutput = new FileOutputStream(target.toFile());
                 BufferedOutputStream bufferedOutput = new BufferedOutputStream(fileOutput)) {
                bufferedOutput.write(
                        "id,session_id,plate,vehicle_type,slot_id,entry_minute,exit_minute,fee_paise\n"
                                .getBytes(StandardCharsets.UTF_8));
                for (Visit visit : visits) {
                    StringBuilder row = new StringBuilder();
                    row.append(csv(visit.id())).append(',')
                            .append(csv(visit.sessionId())).append(',')
                            .append(csv(visit.plate())).append(',')
                            .append(csv(visit.type().name())).append(',')
                            .append(csv(visit.slotId())).append(',')
                            .append(visit.entryMinute()).append(',')
                            .append(visit.exitMinute() == null ? "" : visit.exitMinute()).append(',')
                            .append(visit.feePaise() == null ? "" : visit.feePaise()).append('\n');
                    bufferedOutput.write(row.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
        } catch (IOException error) {
            if (created) {
                try {
                    Files.deleteIfExists(target);
                } catch (IOException cleanupError) {
                    error.addSuppressed(cleanupError);
                }
            }
            throw new StoreException("Could not export visit history to " + target, error);
        }
    }

    public static List<String> preview(Path file) throws StoreException {
        DataValidator.file(file);
        Path source = file.toAbsolutePath().normalize();
        // [U3 | Multiple catch clauses and checked StoreException]
        try {
            if (!Files.isRegularFile(source)) {
                throw new StoreException("Preview file does not exist or is not a regular file: " + source);
            }
            if (Files.size(source) > MAX_PREVIEW_BYTES) {
                throw new StoreException("Preview file exceeds the 1 MiB limit");
            }
            byte[] bytes = readAtMostOneMiB(source);
            String decoded = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
            String[] lines = decoded.split("\\R", -1);
            List<String> result = new ArrayList<>(List.of(lines));
            if (!result.isEmpty() && result.get(result.size() - 1).isEmpty()) {
                result.remove(result.size() - 1);
            }
            return List.copyOf(result);
        } catch (StoreException error) {
            throw error;
        } catch (CharacterCodingException error) {
            throw new StoreException("Preview file is not valid UTF-8", error);
        } catch (IOException error) {
            throw new StoreException("Could not preview file " + source, error);
        }
    }

    private static byte[] readAtMostOneMiB(Path source) throws IOException, StoreException {
        // [U4 | FileInputStream and BufferedInputStream]
        try (FileInputStream fileInput = new FileInputStream(source.toFile());
             BufferedInputStream bufferedInput = new BufferedInputStream(fileInput);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            long total = 0;
            while ((count = bufferedInput.read(buffer)) != -1) {
                total += count;
                if (total > MAX_PREVIEW_BYTES) {
                    throw new StoreException("Preview file exceeds the 1 MiB limit");
                }
                output.write(buffer, 0, count);
            }
            return output.toByteArray();
        }
    }

    private static String csv(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
