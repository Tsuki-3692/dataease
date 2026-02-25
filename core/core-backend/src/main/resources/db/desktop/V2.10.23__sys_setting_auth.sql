UPDATE core_menu
SET auth = 1
WHERE id = 15
   OR pid = 15
   OR pid IN (
     SELECT id
     FROM (
       SELECT id FROM core_menu WHERE pid = 15
     ) AS sys_setting_children
   );
