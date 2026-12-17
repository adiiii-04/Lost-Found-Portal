/**
 * Client-side form & file validation rules mirroring backend validation.
 */
const Validator = (() => {
  const ALLOWED_DOMAINS = ['@lnct.ac.in', '@lnctu.ac.in', '.ac.in', '.edu', '.edu.in'];
  const ALLOWED_MIME = ['image/png', 'image/jpeg', 'image/webp', 'image/gif', 'image/svg+xml'];
  const MAX_BYTES = 5 * 1024 * 1024;

  function validateCollegeEmail(email) {
    const val = (email || '').trim().toLowerCase();
    if (!val) return 'College email is required.';
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(val)) return 'Enter a valid email address.';
    if (!ALLOWED_DOMAINS.some((d) => val.endsWith(d))) {
      return 'Use an official college email (e.g., name@lnct.ac.in or .ac.in / .edu).';
    }
    return '';
  }

  function validateLogin({ collegeEmail, password }) {
    const errors = {};
    const emailErr = validateCollegeEmail(collegeEmail);
    if (emailErr) errors.collegeEmail = emailErr;
    if (!password || password.length < 6) errors.password = 'Password must be at least 6 characters.';
    return errors;
  }

  function validateRegister({ fullName, collegeEmail, password }) {
    const errors = {};
    if (!fullName || fullName.trim().length < 2) errors.fullName = 'Full name must be at least 2 characters.';
    const emailErr = validateCollegeEmail(collegeEmail);
    if (emailErr) errors.collegeEmail = emailErr;
    if (!password || password.length < 6) errors.password = 'Password must be at least 6 characters.';
    return errors;
  }

  function validateReportItem({ title, category, location, eventDate, description }) {
    const errors = {};
    if (!title || title.trim().length < 2) errors.title = 'Item name must be at least 2 characters.';
    if (!category) errors.category = 'Please choose a category.';
    if (!location) errors.location = 'Please select a campus location.';
    if (!eventDate) errors.eventDate = 'Please select the date lost or found.';
    if (!description || description.trim().length < 8) {
      errors.description = 'Description must be at least 8 characters.';
    }
    return errors;
  }

  function validateImageFile(file) {
    if (!file) return '';
    if (!ALLOWED_MIME.includes(file.type)) {
      return 'Unsupported file type. Upload PNG, JPG, WEBP, GIF, or SVG.';
    }
    if (file.size > MAX_BYTES) {
      return 'File exceeds the 5 MB upload limit.';
    }
    return '';
  }

  return {
    validateCollegeEmail,
    validateLogin,
    validateRegister,
    validateReportItem,
    validateImageFile
  };
})();
