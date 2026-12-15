package ipod.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Track {
    private int id;
    private String artist;
    private String album;
    private String title;
    private int year;
    private String file;
}