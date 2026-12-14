const toast = jest.fn((message, options) => {
  if (options && options.variant && toast[options.variant]) {
    toast[options.variant](message, options);
  } else if (toast.default) {
    toast.default(message, options);
  }
  return 'mock-toast-id';
});
toast.success = jest.fn();
toast.error = jest.fn();
toast.info = jest.fn();
toast.warning = jest.fn();
toast.default = jest.fn();
toast.dismiss = jest.fn();
module.exports = {
  toast,
  error: toast.error,
  success: toast.success,
  warning: toast.warning,
  info: toast.info,
  dismiss: toast.dismiss,
  default: toast.default,
};