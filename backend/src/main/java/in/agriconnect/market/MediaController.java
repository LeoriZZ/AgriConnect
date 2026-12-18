package in.agriconnect.market;

import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class MediaController {
    private final MediaService media;
    private final CurrentActor actor;
    MediaController(MediaService media, CurrentActor actor) {
        this.media=media;
        this.actor=actor;
    }

    @PostMapping(value="/me/images",consumes="multipart/form-data")
    public Map<String,String> upload(@RequestParam("file") MultipartFile file) {
        return Map.of("storageKey",media.save(actor.farmer().id,file));
    }

    @DeleteMapping("/me/images/detached")
    public Map<String,Integer> clean(@RequestParam(defaultValue="true") boolean preview) {
        return Map.of(preview ? "eligible" : "removed",media.clean(actor.farmer().id,preview));
    }

    @GetMapping(value="/media/{id}",produces="image/jpeg")
    public byte[] read(@PathVariable UUID id) { return media.read(id); }
}
