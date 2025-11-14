package net.skhu.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import javax.persistence.EntityManager;
import javax.persistence.Query;
import net.skhu.domain.Assign;
import net.skhu.domain.AssignPK;
import net.skhu.domain.Book;
import net.skhu.domain.Defect;
import net.skhu.domain.Department;
import net.skhu.domain.Document;
import net.skhu.domain.Lecture;
import net.skhu.domain.Locker;
import net.skhu.domain.Rent;
import net.skhu.domain.User;
import net.skhu.model.Pagination;
import net.skhu.repository.AssignRepository;
import net.skhu.repository.BookRepository;
import net.skhu.repository.DefectRepository;
import net.skhu.repository.DepartmentRepository;
import net.skhu.repository.DocumentRepository;
import net.skhu.repository.LectureRepository;
import net.skhu.repository.LockerRepository;
import net.skhu.repository.RentRepository;
import net.skhu.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaContext;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RBController {

	static User logInUser = null;

	@Autowired BookRepository bookRepository;
	@Autowired UserRepository userRepository;
	@Autowired RentRepository rentRepository;
	@Autowired LectureRepository lectureRepository;
	@Autowired DocumentRepository documentRepository;
	@Autowired DepartmentRepository departmentRepository;
	@Autowired DefectRepository defectRepository;
	@Autowired LockerRepository lockerRepository;
	@Autowired AssignRepository assignRepository;
	@Autowired JpaContext jpaContext;

	@RequestMapping("/")
	public String logIn() {
		return "login";
	}

	@RequestMapping(value = "login", method = RequestMethod.GET)
	public String logInG(Model model) {
		return "login";
	}

	@RequestMapping(value = "login", method = RequestMethod.POST)
	public String logInS(@ModelAttribute("user") User user, RedirectAttributes redirectAttributes, Model m) {
		User db = userRepository.findById(user.getId()).orElse(null);
		if (db != null) {
			Long uId = user.getId(), dId = db.getId();
			String uPw = user.getPasswordHash(), dPw = db.getPasswordHash();
			boolean id = uId != null && uId.equals(dId);
			boolean pw = (uPw != null && dPw != null) && uPw.equals(dPw);
			boolean result = id && pw;
			if (result) {
				redirectAttributes.addFlashAttribute("user", db);
				logInUser = db;
				return "redirect:front";
			}
		}
		m.addAttribute("fail", true);
		return "login";
	}

	@RequestMapping(value = "/front", method = RequestMethod.GET)
	public String frontG(Model model, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		model.addAttribute("loginuser", logInUser);
		return "front";
	}

	@RequestMapping(value = "/front", method = RequestMethod.POST)
	public String frontP(Model model, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		model.addAttribute("loginuser", logInUser);
		return "front";
	}

	@RequestMapping("/logout")
	public String logOut() {
		logInUser = null;
		return "login";
	}

	@RequestMapping(value = "rent", method = RequestMethod.GET)
	public String rent(Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		return "rent/rent";
	}

	@RequestMapping(value = "rent", method = RequestMethod.POST)
	public String rentP(Model m, @RequestParam("bid") int bid, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("book", bookRepository.getOne((long) bid));
		m.addAttribute("loginuser", logInUser);
		return "rent/rent";
	}

	@RequestMapping(value = "rents", method = RequestMethod.POST)
	public String rnetS(Model m, @RequestParam("bid") int bid, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("loginuser", logInUser);
		Book book = bookRepository.getOne((long) bid);
		boolean available = book.getAvailable() != null && book.getAvailable();
		if (available) {
			Rent rent = new Rent();
			rent.setUser(logInUser);
			rent.setBook(book);
			rent.setRentDate(LocalDate.now());
			LocalDate ret = LocalDate.of(2020, 6, 26);
			rent.setReturnDate(ret);
			rentRepository.save(rent);
			Integer rented = book.getRented() == null ? 0 : book.getRented();
			book.setRented(rented + 1);
			bookRepository.save(book);
			m.addAttribute("rentS", true);
			return "front";
		} else {
			m.addAttribute("fail", true);
			return "rent/rent";
		}
	}

	@RequestMapping(value = "booksj", produces = "application/json", method = RequestMethod.GET)
	@ResponseBody
	public List<Book> booksJ() {
		return bookRepository.findAll();
	}

	@RequestMapping("booksl")
	public String list(net.skhu.model.Pagination pagination, Model model, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		List<Rent> rlist = rentRepository.findAll();
		Set<Long> rentedBookIds = rlist.stream().map(r -> r.getBook().getId()).collect(Collectors.toSet());
		List<Book> blist = bookRepository.findAll();
		for (Book b : blist) {
			boolean rentedOut = rentedBookIds.contains(b.getId()) && b.getVolume() != null && b.getRented() != null && b.getVolume().intValue() == b.getRented().intValue();
			b.setAvailable(!rentedOut);
		}
		bookRepository.saveAll(blist);
		model.addAttribute("loginuser", logInUser);
		int page = Math.max(0, pagination.getPg() - 1);
		int size = Math.max(1, pagination.getSz());
		Page<Book> pageData = bookRepository.findAll(PageRequest.of(page, size));
		model.addAttribute("list", pageData.getContent());
		return "book/books";
	}

	@RequestMapping(value = "usersj", produces = "application/json", method = RequestMethod.GET)
	@ResponseBody
	public List<User> usersJ() {
		return userRepository.findAll();
	}

	@RequestMapping(value = "signup", method = RequestMethod.GET)
	public String signUpG(Model model) {
		User user = (User) model.getAttribute("user");
		model.addAttribute("deptList", departmentRepository.findAll());
		return "user/signup";
	}

	@RequestMapping(value = "signup", method = RequestMethod.POST, produces = "text/plain;charset=UTF-8")
	public String signUpP(Model model, RedirectAttributes redirectAttributes,
						  @RequestParam(value = "user_id", required = false, defaultValue = "0") int id,
						  @RequestParam(value = "user_name", required = false, defaultValue = "D") String name,
						  @RequestParam(value = "user_pw", required = false, defaultValue = "D") String pw,
						  @RequestParam(value = "user_pwc", required = false, defaultValue = "D") String pc,
						  @RequestParam(value = "user_email", required = false, defaultValue = "D") String email,
						  @RequestParam(value = "user_hp", required = false, defaultValue = "D") String hp,
						  @RequestParam(value = "user_grade", required = false, defaultValue = "0") int grade,
						  @RequestParam(value = "user_depart", required = false, defaultValue = "0") int dId,
						  @RequestParam(value = "user_agree", required = false, defaultValue = "false") boolean agree,
						  @RequestParam(value = "login", required = false, defaultValue = "false") boolean login) throws Exception {
		if (login) {
			model.addAttribute("deptList", departmentRepository.findAll());
			return "user/signup";
		}
		Department department = departmentRepository.getOne((long) dId);
		boolean pwc = pw.equals(pc);

		User u = new User();
		u.setId((long) id);
		u.setName(name);
		if (pwc) u.setPasswordHash(pw);
		u.setGrade(grade);
		u.setDepartment(department);
		u.setAgree(agree);
		u.setEmail(email);
		u.setPhone(hp);

		if (pwc && agree) {
			model.addAttribute("user", u);
			redirectAttributes.addFlashAttribute("user", u);
			redirectAttributes.addAttribute("user", u);
			return "redirect:signups";
		} else {
			model.addAttribute("deptList", departmentRepository.findAll());
			model.addAttribute(u);
			return "user/signup";
		}
	}

	@RequestMapping("signupp")
	public String signInP() {
		return "user/signupp";
	}

	@RequestMapping(value = "signups", method = RequestMethod.GET)
	public String signupSG(Model model) {
		User user = (User) model.getAttribute("user");
		if (user == null) {
			return "login";
		}
		return "user/signupsuc";
	}

	@RequestMapping(value = "signups", method = RequestMethod.POST)
	public String signupSP(Model model, User user, RedirectAttributes rm,
						   @RequestParam("departmentId") int dId,
						   @RequestParam("confirm") boolean c) {
		user.setDepartment(departmentRepository.getOne((long) dId));
		if (c) {
			Optional<User> existing = userRepository.findById(user.getId());
			if (!existing.isPresent()) {
				userRepository.save(user);
				rm.addFlashAttribute("signup", true);
			} else {
				rm.addFlashAttribute("signup", false);
			}
			return "redirect:/login";
		} else {
			rm.addFlashAttribute("user", user);
			return "redirect:signup";
		}
	}

	@RequestMapping("query")
	public String query() {
		return "query";
	}

	@ResponseBody
	@RequestMapping("jpql")
	public Object jpql(@RequestParam("query") String q) {
		EntityManager manager = jpaContext.getEntityManagerByManagedType(User.class);
		Query query = manager.createQuery(q);
		Object r = query.getResultList();
		return r;
	}

	@RequestMapping("jquery")
	public String jquery(Model model) {
		User user = userRepository.getOne(201732009L);
		user.setId(202032001L);
		return "front";
	}

	@RequestMapping(value = "jqueryuser", produces = "application/json", method = RequestMethod.GET)
	@ResponseBody
	public List<User> jqueryU(Model model) {
		return userRepository.findAll();
	}

	@RequestMapping(value = "rentsj", produces = "application/json", method = RequestMethod.GET)
	@ResponseBody
	public List<Rent> rentsJ() {
		return rentRepository.findAll();
	}

	@RequestMapping(value = "lecturesj", produces = "application/json", method = RequestMethod.GET)
	@ResponseBody
	public List<Lecture> lecturesJ() {
		return lectureRepository.findAll();
	}

	@RequestMapping(value = "documentsj", produces = "application/json", method = RequestMethod.GET)
	@ResponseBody
	public List<Document> documentsJ() {
		return documentRepository.findAll();
	}

	@RequestMapping(value = "defectsj", produces = "application/json", method = RequestMethod.GET)
	@ResponseBody
	public List<Defect> defectsJ() {
		return defectRepository.findAll();
	}

	@RequestMapping(value = "departmentsj", produces = "application/json", method = RequestMethod.GET)
	@ResponseBody
	public List<Department> departmentsJ() {
		return departmentRepository.findAll();
	}

	@RequestMapping("img")
	public String img() {
		return "imgtest";
	}

	@RequestMapping("halls")
	public String halls(Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("loginuser", logInUser);
		return "hall/halls";
	}

	@RequestMapping("it6")
	public String hall6(@RequestParam(value = "hid", required = false, defaultValue = "0") int hid,
						Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("hid", hid);
		m.addAttribute("loginuser", logInUser);
		return "hall/IT6/floors";
	}

	@RequestMapping(value = "it6/f1", method = RequestMethod.GET)
	public String it6F1(@RequestParam(value = "fid", required = false, defaultValue = "0") int fid,
						@RequestParam(value = "hid", required = false, defaultValue = "0") int hid,
						Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("loginuser", logInUser);
		m.addAttribute("hid", hid);
		m.addAttribute("fid", fid);
		m.addAttribute("locker", new Locker());
		return "hall/IT6/floor1";
	}

	@RequestMapping(value = "it6/f1", method = RequestMethod.POST)
	public String it6F1L(
			@RequestParam(value = "lid", required = false, defaultValue = "0") int lid,
			@RequestParam(value = "fid", required = false, defaultValue = "0") int fid,
			@RequestParam(value = "hid", required = false, defaultValue = "0") int hid,
			@RequestParam(value = "lnum", required = false, defaultValue = "0") int lnum,
			@RequestParam(value = "apply", required = false, defaultValue = "false") boolean apply,
			@RequestParam(value = "clnum", required = false, defaultValue = "0") int clnum,
			@RequestParam(value = "clcolumn", required = false, defaultValue = "0") int clcolumn,
			@RequestParam(value = "clrow", required = false, defaultValue = "0") int clrow,
			Model m, Locker locker, RedirectAttributes rdm) {
		if (logInUser == null) {
			rdm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("loginuser", logInUser);

		if (apply) {
			int num = clnum % 1000;
			int col = clnum / 100000;
			int row = (clnum % 100000) / 1000;
			locker.setLineNo(num);
			locker.setColNo(col);
			locker.setRowNo(row);
			String sid = "" + hid + fid + lid + clnum;
			locker.setId(Long.parseLong(sid));
			lockerRepository.save(locker);

			List<Assign> pAssign = assignRepository.findByUser_Id(logInUser.getId());
			if (pAssign != null) {
				for (Assign a : pAssign) assignRepository.delete(a);
			}

			AssignPK assignPK = new AssignPK();
			assignPK.setUserId(logInUser.getId());
			assignPK.setLockerId(locker.getId());

			Assign assign = new Assign();
			assign.setId(assignPK);
			assign.setUser(logInUser);
			assign.setLocker(locker);
			assignRepository.save(assign);

			logInUser.setLocker(locker);
			userRepository.save(logInUser);

			rdm.addFlashAttribute("assign", true);
			return "redirect:/front";
		}

		m.addAttribute("lid", lid);
		m.addAttribute("clnum", lnum);
		m.addAttribute("lnum", lnum % 1000);
		m.addAttribute("lyid", lnum % 100000 / 1000);
		m.addAttribute("lxid", lnum / 100000);
		m.addAttribute("fid", fid);

		List<Long> llist = assignRepository.findAll().stream()
				.map(a -> a.getLocker().getId())
				.distinct()
				.collect(Collectors.toList());
		m.addAttribute("llist", llist);
		m.addAttribute("hid", hid);

		return "hall/IT6/floor1-" + lid;
	}

	@RequestMapping("imgtest")
	public String imgT(@RequestParam(value = "fid", required = false, defaultValue = "0") int fid,
					   Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		return "hall/IT6/front";
	}

	@RequestMapping("def")
	public String def(Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("loginuser", logInUser);
		return "default";
	}

	@RequestMapping("mypage")
	public String mypage(Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("loginuser", logInUser);
		List<Rent> rlist = rentRepository.findByUser_Id(logInUser.getId());
		m.addAttribute("list", rlist);
		return "retrieve/mypage";
	}

	@RequestMapping("return")
	public String returnG(@RequestParam("return") int rid, Model m) {
		Rent rent = rentRepository.getOne((long) rid);
		m.addAttribute("rent", rent);
		m.addAttribute("loginuser", logInUser);
		return "rent/return";
	}

	@RequestMapping(value = "return", method = RequestMethod.POST)
	public String returnP(@RequestParam("confirm") boolean confirm,
						  @RequestParam("return") int rid, Model m) {
		if (confirm) {
			Rent rent = rentRepository.getOne((long) rid);
			rentRepository.delete(rent);
			Book book = rent.getBook();
			Integer rented = book.getRented() == null ? 0 : book.getRented();
			if (rented > 0) book.setRented(rented - 1);
			bookRepository.save(book);
			return "redirect:mypage";
		}
		return "front";
	}

	@RequestMapping("frontp")
	public String frontPast(Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("loginuser", logInUser);
		return "front-p";
	}

	@RequestMapping("fronts")
	public String frontSide(Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("loginuser", logInUser);
		return "front-side";
	}

	@RequestMapping("book/reg")
	public String bookRegisterG(Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("loginuser", logInUser);
		return "book/reg";
	}

	@RequestMapping(value = "book/reg", method = RequestMethod.POST)
	public String bookRegisterP(Model m, RedirectAttributes rm, Book book) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		book.setAvailable(true);
		bookRepository.save(book);
		m.addAttribute("loginuser", logInUser);
		rm.addFlashAttribute("register", true);
		return "redirect:/book/reg";
	}

	@RequestMapping("admin")
	public String adminG(Model m, RedirectAttributes rm) {
		if (logInUser == null) {
			rm.addFlashAttribute("logout", true);
			return "redirect:/login";
		}
		m.addAttribute("loginuser", logInUser);
		return "admin/afront";
	}
}