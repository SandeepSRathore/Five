package team;

import jakarta.mail.*;
import jakarta.mail.internet.MimeUtility;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.io.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.stereotype.Component;

@Component
class Sources {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final JsonMapper mapper = new JsonMapper();

    JsonNode get(String url) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(25))
            .header("User-Agent","PersonalFive/1.0").build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode()!=200) throw new IOException("Source unavailable");
        return mapper.readTree(response.body());
    }

    String jobs() throws Exception {
        return selectJobs(get("https://remotive.com/api/remote-jobs?search=java").path("jobs"));
    }

    static String selectJobs(JsonNode jobs) throws IOException {
        if (!jobs.isArray()) throw new IOException();
        var lines = new LinkedHashSet<String>();
        for (var job : jobs) {
            String title = job.path("title").asString("");
            String region = job.path("candidate_required_location").asString("");
            if (!title.toLowerCase(Locale.ROOT).matches(".*\\b(java|spring|jvm)\\b.*")
                || !region.toLowerCase(Locale.ROOT).matches(".*\\b(india|worldwide|anywhere|asia|apac)\\b.*")) continue;
            lines.add(title+" | "+job.path("company_name").asString("")+" | "+region+" | "+
                job.path("salary").asString("")+" | "+job.path("url").asString(""));
            if (lines.size()==10) break;
        }
        return lines.isEmpty() ? "" : "Source: Remotive\n"+String.join("\n", lines);
    }

    String news() throws Exception {
        var hits = get("https://hn.algolia.com/api/v1/search_by_date?tags=story&numericFilters=points%3E10&hitsPerPage=20").path("hits");
        if (!hits.isArray()) throw new IOException();
        var rows = new ArrayList<String>();
        for (var h : hits) rows.add(h.path("created_at").asString("")+" "+h.path("title").asString("")+
            " https://news.ycombinator.com/item?id="+h.path("objectID").asString(""));
        return String.join("\n",rows);
    }

    boolean hasMail() {
        return System.getenv("GMAIL_USER")!=null && System.getenv("GMAIL_APP_PASSWORD")!=null;
    }

    String inbox() throws Exception {
        if (!hasMail()) throw new IllegalStateException("Mail disabled");
        var props = new Properties();
        props.setProperty("mail.imaps.ssl.checkserveridentity","true");
        props.setProperty("mail.imaps.connectiontimeout","10000");
        props.setProperty("mail.imaps.timeout","15000");
        props.setProperty("mail.imaps.peek","true");
        var rows = new ArrayList<String>();
        try (var store = Session.getInstance(props).getStore("imaps")) {
            store.connect("imap.gmail.com", System.getenv("GMAIL_USER"), System.getenv("GMAIL_APP_PASSWORD"));
            try (var folder = store.getFolder("INBOX")) {
                folder.open(Folder.READ_ONLY);
                int count = folder.getMessageCount();
                for (int i=count;i>Math.max(0,count-40) && rows.size()<6;i--) {
                    Message m = folder.getMessage(i);
                    if (!m.isSet(Flags.Flag.SEEN)) rows.add(Arrays.toString(m.getFrom())+" | "+
                        m.getSubject()+" | "+excerpt(m));
                }
            }
        }
        return String.join("\n",rows);
    }

    private String excerpt(Part part) throws Exception {
        if (Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition()) || part.getFileName()!=null) return "";
        if (part.isMimeType("text/plain")) {
            try (var reader = new InputStreamReader(part.getInputStream(),MimeUtility.javaCharset(
                    Optional.ofNullable(new jakarta.mail.internet.ContentType(part.getContentType()).getParameter("charset")).orElse("UTF-8")))) {
                char[] buf = new char[650];
                return new String(buf,0,Math.max(0,reader.read(buf)));
            }
        }
        if (part.isMimeType("multipart/*")) {
            Multipart parts = (Multipart) part.getContent();
            for (int i=0;i<parts.getCount();i++) {
                String value = excerpt(parts.getBodyPart(i));
                if (!value.isBlank()) return value;
            }
        }
        return "";
    }
}
