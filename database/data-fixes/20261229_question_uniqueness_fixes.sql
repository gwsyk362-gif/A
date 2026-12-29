-- 2026-12-29 去除完全重复题（AI 辅助起草替换题，待本人复核）；执行前请备份数据库。
SET NAMES utf8mb4;
START TRANSACTION;

UPDATE questions
SET ques_content = '已知一棵二叉树的前序遍历为ABDEC，中序遍历为DBEAC，则其后序遍历为（ ）。',
    ques_options = 'A. DEBCA B. DEBAC C. DBEAC D. EDBAC',
    ques_answer = 'A',
    ques_analysis = '前序遍历先访问根，因此A为根；中序遍历中A左侧的DBE为左子树、右侧的C为右子树。左子树前序为BDE，故B是左子树根；中序DBE说明D为B的左孩子、E为右孩子，C为A的右孩子。后序遍历为DEBCA，选A。',
    ques_score = 1500
WHERE ques_id = 57;

UPDATE questions
SET ques_content = '在AVL树中，若某结点的平衡因子为2，且其左孩子的平衡因子为-1，则应对以该结点为根的子树进行（ ）调整。',
    ques_options = 'A. LL B. RR C. LR D. RL',
    ques_answer = 'C',
    ques_analysis = '平衡因子等于左子树高度减右子树高度。结点平衡因子为2说明其左子树比右子树高2；左孩子平衡因子为-1说明左孩子的右子树更高，插入发生在左孩子的右子树，属于LR型。应先对左孩子左旋，再对该结点右旋，选C。',
    ques_score = 1500
WHERE ques_id = 78;

COMMIT;
