package com.alumni.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
	@GetMapping({"/", "/index.jsp"})
	public String home() {
		return "home";
	}

	@GetMapping({"/member.jsp", "/moderator.jsp"})
	public String legacyMemberDashboard() {
		return "redirect:/";
	}

	@GetMapping({"/indexJS.jsp", "/Redirect.jsp", "/contectus.jsp", "/demoSVN.jsp", "/studenttest.jsp",
			"/Noscript.jsp"})
	public String legacyHomeRedirect() {
		return "redirect:/";
	}

	@GetMapping("/MsgDemo.jsp")
	public String legacyMessageDemoRedirect() {
		return "redirect:/messages";
	}

	@GetMapping("/tmpFAQ.jsp")
	public String legacyFaqRedirect() {
		return "redirect:/tempFAQ/tempFAQ.html";
	}

	@GetMapping("/redirectCommentPage.jsp")
	public String legacyCommentRedirect() {
		return "redirect:/forum";
	}

	@GetMapping({"/redirectGellary.jsp", "/GalleryDisplay.jsp"})
	public String legacyGalleryRedirect() {
		return "redirect:/gallery";
	}
}
