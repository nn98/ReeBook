package net.skhu.service;

import java.util.Optional;
import net.skhu.domain.Department;
import net.skhu.domain.User;
import net.skhu.repository.DepartmentRepository;
import net.skhu.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final DepartmentRepository departmentRepository;

	public UserService(UserRepository userRepository,
					   DepartmentRepository departmentRepository) {
		this.userRepository = userRepository;
		this.departmentRepository = departmentRepository;
	}

	@Transactional
	public User register(User user, Long departmentId) {
		if (departmentId != null) {
			Optional<Department> dept = departmentRepository.findById(departmentId);
			dept.ifPresent(user::setDepartment);
		}
		return userRepository.save(user);
	}
}