package light.house.basic.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {

    private int code;
    private T data;
    private String msg;

    public static <T> Result<T> ok() { return new Result<>(0, null, "success"); }
    public static <T> Result<T> ok(T data) { return new Result<>(0, data, "success"); }
    public static <T> Result<T> ok(T data, String msg) { return new Result<>(0, data, msg); }
    public static <T> Result<T> fail(String msg) { return new Result<>(-1, null, msg); }
    public static <T> Result<T> fail(int code, String msg) { return new Result<>(code, null, msg); }
}
