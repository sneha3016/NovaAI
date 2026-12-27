package com.novaai;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import java.util.Map;
@RestControllerAdvice
class Errors {
 @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
 Map<String,String> bad(IllegalArgumentException e){return Map.of("error",e.getMessage());}
 @ExceptionHandler(IllegalStateException.class) @ResponseStatus(HttpStatus.BAD_GATEWAY)
 Map<String,String> state(IllegalStateException e){return Map.of("error",e.getMessage());}
 @ExceptionHandler(MaxUploadSizeExceededException.class) @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
 Map<String,String> size(MaxUploadSizeExceededException e){return Map.of("error","Upload too large. Maximum is 20 MB per image in this starter.");}
}
