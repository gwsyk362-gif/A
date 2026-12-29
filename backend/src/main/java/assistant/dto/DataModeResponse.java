package assistant.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataModeResponse {
    private String mode;
    private String label;
    private String description;
    private boolean mockWritesEnabled;
}
