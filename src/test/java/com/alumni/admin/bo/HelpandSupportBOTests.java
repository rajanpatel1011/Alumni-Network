package com.alumni.admin.bo;

import com.alumni.admin.beans.HelpandSupportBEAN;
import com.alumni.admin.dao.HelpandSupportDAO;
import com.alumni.service.EmailDeliveryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HelpandSupportBOTests {
    @Mock
    private HelpandSupportDAO helpAndSupportDAO;

    @Mock
    private EmailDeliveryService emailDeliveryService;

    @Test
    void replyUsesStoredRecipientAndDeletesOnlyAfterDelivery() throws SQLException {
        HelpandSupportBEAN request = new HelpandSupportBEAN();
        request.setH_id(23);
        request.setEmail_id("stored@example.com");
        when(helpAndSupportDAO.findHelpandSupport(23)).thenReturn(request);
        HelpandSupportBO service = new HelpandSupportBO(helpAndSupportDAO, emailDeliveryService);

        assertTrue(service.replyToRequest(23, "We can help."));

        InOrder order = inOrder(helpAndSupportDAO, emailDeliveryService);
        order.verify(helpAndSupportDAO).findHelpandSupport(23);
        order.verify(emailDeliveryService).sendSupportReply("stored@example.com", "We can help.");
        order.verify(helpAndSupportDAO).deleteHelpandSupport(23);
    }

    @Test
    void failedEmailDeliveryDoesNotDeleteRequest() throws SQLException {
        HelpandSupportBEAN request = new HelpandSupportBEAN();
        request.setEmail_id("stored@example.com");
        when(helpAndSupportDAO.findHelpandSupport(23)).thenReturn(request);
        org.mockito.Mockito.doThrow(new MailSendException("SMTP unavailable"))
                .when(emailDeliveryService).sendSupportReply("stored@example.com", "Retry");
        HelpandSupportBO service = new HelpandSupportBO(helpAndSupportDAO, emailDeliveryService);

        org.junit.jupiter.api.Assertions.assertThrows(MailSendException.class,
                () -> service.replyToRequest(23, "Retry"));

        verify(helpAndSupportDAO, never()).deleteHelpandSupport(23);
    }

    @Test
    void missingRequestIsNotSentOrDeleted() throws SQLException {
        when(helpAndSupportDAO.findHelpandSupport(23)).thenReturn(null);
        HelpandSupportBO service = new HelpandSupportBO(helpAndSupportDAO, emailDeliveryService);

        assertFalse(service.replyToRequest(23, "We can help."));

        verify(emailDeliveryService, never()).sendSupportReply(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString());
        verify(helpAndSupportDAO, never()).deleteHelpandSupport(23);
    }
}
