package studio.jiangnan.response;

public class DeepSeekResponse {
    private Choice[] choices;

    public static class Choice {
        private Message message;

        public static class Message {
            private String content;

            public String getContent() { return content; }
            public void setContent(String content) { this.content = content; }
        }

        public Message getMessage() { return message; }
        public void setMessage(Message message) { this.message = message; }
    }

    public String getFirstChoiceContent() {
        if (choices != null && choices.length > 0 && choices[0].message != null) {
            return choices[0].message.content;
        }
        return null;
    }

    public Choice[] getChoices() { return choices; }
    public void setChoices(Choice[] choices) { this.choices = choices; }
}