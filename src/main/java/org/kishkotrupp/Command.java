package org.kishkotrupp;

public enum Command {
    START("/start"),
    LIST("/list"),
    HELP("/help"),
    BACK("back"),
    MENU_TICKETS("menu:tickets"),
    MENU_LECTURES("menu:lectures"),
    SUBJ("subj:"),
    FILE("file:"),
    RATE("rate:"),
    SESSION("/session"),
    ADD_EXAM("/add_exam"),
    EDIT_EXAMS("edit_exams"),
    DELETE_EXAM("delete_exam:"),
    EDIT_EXAM_DATE("editdate:"),
    EDIT_EXAM_MENU("exammenu:"),
    ADD_RESULT("/add_result"),
    STATS("stats"),
    CLEAR_EXAMS("/clear_exams");


    private final String value;

    Command(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static Command fromString(String text) {
        for (Command cmd : values()) {
            if (text.startsWith(cmd.value)) {
                return cmd;
            }
        }
        return null;
    }
}
