-- Dev3 / chatbot: link to an enquiry, simpler keyword column, starter FAQ (FR-COM-08, 09).
ALTER TABLE chatbot_conversation ADD COLUMN ref_no VARCHAR(40);

ALTER TABLE chatbot_faq ALTER COLUMN keywords DROP DEFAULT;
ALTER TABLE chatbot_faq ALTER COLUMN keywords TYPE TEXT USING array_to_string(keywords, ',');
ALTER TABLE chatbot_faq ALTER COLUMN keywords SET DEFAULT '';

-- Answers avoid amounts and dates until the team confirms them.
INSERT INTO chatbot_faq (question, answer, category, keywords) VALUES
 ('What courses do you offer?', 'You can browse all programmes on the Programmes page without logging in.',
  'COURSES', 'course,courses,programme,programmes,degree,degrees'),
 ('How much are the fees?', 'Fees differ by programme. Please check the programme page, or ask to speak to a counsellor.',
  'FEES', 'fee,fees,cost,price,payment,installment,instalment'),
 ('What are the entry requirements?', 'Entry requirements differ by programme. Check the programme page. You can still send an enquiry if you are not sure you qualify.',
  'ENTRY', 'entry requirements,entry requirement,requirements,eligibility,eligible,qualify,qualification'),
 ('How do I check my enquiry status?', 'Use Track Status with your reference number and the one-time code we send you.',
  'STATUS', 'status,track,tracking,reference number,my enquiry'),
 ('How do I apply?', 'Start with an enquiry from the Start Enquiry button. You will then be able to start your application.',
  'APPLY', 'apply,application,register,enrol,enroll');
