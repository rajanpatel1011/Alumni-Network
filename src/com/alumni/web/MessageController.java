package com.alumni.web;

import com.alumni.beans.LoginBEAN;
import com.alumni.beans.MsgBEAN;
import com.alumni.beans.SearchMembersBEAN;
import com.alumni.bo.MsgBO;
import com.alumni.bo.SearchMembersBO;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.List;

@Controller
public class MessageController {
    private static final Logger logger = LoggerFactory.getLogger(MessageController.class);

    private final MsgBO msgBO;
    private final SearchMembersBO searchMembersBO;

    public MessageController(MsgBO msgBO, SearchMembersBO searchMembersBO) {
        this.msgBO = msgBO;
        this.searchMembersBO = searchMembersBO;
    }

    @GetMapping({"/messages", "/MsgSERVLET", "/Message.jsp"})
    public String messages(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                           Model model,
                           HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        try {
            List<MsgBEAN> messages = msgBO.msg(user.getM_id());
            List<SearchMembersBEAN> recipients =
                    searchMembersBO.getDirectory(null, null, user.getM_id());
            model.addAttribute("messages", messages == null ? List.of() : messages);
            model.addAttribute("recipients", recipients == null ? List.of() : recipients);
            return "messages";
        } catch (ClassNotFoundException | SQLException exception) {
            logger.error("Messages could not be loaded for member {}", user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Messages are temporarily unavailable.", exception);
        }
    }

    @PostMapping({"/messages/send", "/MsgCreateSERVLET"})
    public String sendMessage(@SessionAttribute(name = "loginBEAN", required = false) LoginBEAN user,
                              @RequestParam(name = "recipientId", required = false) Integer recipientId,
                              @RequestParam(name = "recipient", required = false) String recipientName,
                              @RequestParam(name = "f1", required = false) String legacyRecipientName,
                              @RequestParam(name = "message", required = false) String message,
                              @RequestParam(name = "f2", required = false) String legacyMessage,
                              HttpServletResponse response) {
        if (user == null) {
            return "redirect:/login?validation=2";
        }
        setNoCache(response);
        String recipient = recipientName != null ? recipientName : legacyRecipientName;
        String text = message != null ? message : legacyMessage;
        if ((recipientId == null && (recipient == null || recipient.isBlank()))
                || text == null || text.isBlank() || text.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message details are invalid.");
        }

        try {
            int sent = msgBO.send(user.getM_id(), recipientId, recipient, text.trim());
            if (sent < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Recipient was not found.");
            }
            if (sent == 0) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "The message could not be sent.");
            }
        } catch (SQLException exception) {
            logger.error("Message could not be sent by member {}", user.getM_id(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The message could not be sent.", exception);
        }
        return "redirect:/messages";
    }

    private void setNoCache(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache,no-store,must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");
    }
}
