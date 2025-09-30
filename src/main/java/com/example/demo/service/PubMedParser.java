package com.example.demo.service;

import com.example.demo.document_and_entity.Case;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.List;

public class PubMedParser {

    public static String getElementText(Element parent, String tagName) {
        NodeList nodes = parent.getElementsByTagName(tagName);
        if (nodes.getLength() > 0) return nodes.item(0).getTextContent();
        return null;
    }

    public static String getAuthors(Element article) {
        NodeList authorNodes = article.getElementsByTagName("Author");
        List<String> authors = new ArrayList<>();
        for (int i = 0; i < authorNodes.getLength(); i++) {
            Element author = (Element) authorNodes.item(i);
            String lastName = getElementText(author, "LastName");
            String foreName = getElementText(author, "ForeName");
            if (lastName != null && foreName != null) authors.add(foreName + " " + lastName);
        }
        return String.join(", ", authors);
    }

    public static String getPubDate(Element article) {
        NodeList pubDateNodes = article.getElementsByTagName("PubDate");
        if (pubDateNodes.getLength() > 0) {
            Element pubDate = (Element) pubDateNodes.item(0);
            String year = getElementText(pubDate, "Year");
            String month = getElementText(pubDate, "Month");
            String day = getElementText(pubDate, "Day");
            return (year != null ? year : "") + (month != null ? "-" + month : "") + (day != null ? "-" + day : "");
        }
        return null;
    }

    public static String getArticleId(Element article, String idType) {
        NodeList ids = article.getElementsByTagName("ArticleId");
        for (int i = 0; i < ids.getLength(); i++) {
            Element idElem = (Element) ids.item(i);
            if (idType.equals(idElem.getAttribute("IdType"))) return idElem.getTextContent();
        }
        return null;
    }

    // Case 객체에 값 채우기
    public static Case parseArticleToCase(Element article) {
        Case c = new Case();

        c.setTitle(getElementText(article, "ArticleTitle"));
        c.setDescription(getElementText(article, "AbstractText"));
        c.setAuthors(getAuthors(article));
        c.setPubDate(getPubDate(article));

        String doi = getArticleId(article, "doi");
        if (doi != null && !doi.isEmpty()) c.setLink("https://doi.org/" + doi);
        else c.setLink("https://pubmed.ncbi.nlm.nih.gov/" + getElementText(article, "PMID"));

        return c;
    }
}
